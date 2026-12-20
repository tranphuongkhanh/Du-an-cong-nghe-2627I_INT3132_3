package org.example.backend.service.ai;

import lombok.RequiredArgsConstructor;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.AiAdviceRequest;
import org.example.backend.dto.response.*;
import org.example.backend.dto.response.AiAdviceResponse.*;
import org.example.backend.dto.response.AiDecision.Status;
import org.example.backend.entity.PatientProfile;
import org.example.backend.exception.*;
import org.example.backend.repository.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AiAdviceService {
    private final AiConversationService history;
    private final GroqClient groq;
    private final AiSafetyPolicy safety;
    private final PatientProfileRepository profiles;
    private final SpecialtyRepository specialties;
    private final AppProperties properties;
    private final Map<Long, List<Instant>> attempts = new HashMap<>();

    public List<DemoProfile> demoProfiles(long owner) {
        return profiles.findAllByAccountIdOrderByIdAsc(owner).stream()
                .filter(p -> properties.getAi().getDemoProfileIds().contains(p.getId()))
                .map(p -> new DemoProfile(p.getId(), p.getFullName())).toList();
    }

    private Map<String, Object> context(long owner, Long profileId) {
        if (profileId == null) return Map.of();
        PatientProfile p = profiles.findByIdAndAccountId(profileId, owner)
                .filter(item -> properties.getAi().getDemoProfileIds().contains(item.getId()))
                .orElseThrow(() -> new BadRequestException("Hồ sơ không thuộc bộ dữ liệu demo. Hãy bắt đầu tư vấn mới."));
        var data = new HashMap<String, Object>();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (p.getDob() != null && !p.getDob().isAfter(today) && !p.getDob().equals(LocalDate.of(2000, 1, 1)))
            data.put("age", Period.between(p.getDob(), today).getYears());
        if (p.getGender() != null) data.put("gender", p.getGender().name());
        data.put("allergies", safety.clean(p.getAllergies()));
        data.put("medicalHistory", safety.clean(p.getMedicalHistory()));
        return data;
    }

    private synchronized void limit(long owner) {
        Instant now = Instant.now();
        attempts.values().removeIf(times -> {
            times.removeIf(t -> t.isBefore(now.minusSeconds(60)));
            return times.isEmpty();
        });
        var times = attempts.computeIfAbsent(owner, id -> new ArrayList<>());
        if (times.size() >= 10) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "Bạn đã gửi nhiều tin trong một phút. Hãy thử lại sau.");
        times.add(now);
    }

    public AiAdviceResponse advise(long owner, AiAdviceRequest input) {
        var previous = history.previous(owner, input.requestId());
        if (previous.isPresent()) return history.detail(owner, previous.get());
        var chat = input.conversationId() == null ? null : history.get(owner, input.conversationId());
        if (chat != null && (chat.status() != Status.ASK || !Objects.equals(chat.version(), input.version())))
            throw new ConflictException("Hãy mở lại lịch sử hoặc bắt đầu tư vấn mới.");
        if (chat != null && input.profileId() != null)
            throw new BadRequestException("Để đổi người khám, hãy bắt đầu tư vấn mới.");

        Long profileId = chat == null ? input.profileId() : chat.profileId();
        var profile = context(owner, profileId);
        AiDecision result;
        String name = null;
        if (safety.urgent(input.symptoms())) {
            result = safety.emergency();
        } else {
            limit(owner);
            Map<Long, String> catalog = new LinkedHashMap<>();
            specialties.findByActiveTrueOrderByNameAsc().forEach(s -> catalog.put(s.getId(), s.getName()));
            List<Message> messages = new ArrayList<>();
            if (chat != null) chat.messages().forEach(m -> messages.add(new Message(m.role(), safety.clean(m.content()))));
            messages.add(new Message("user", safety.clean(input.symptoms())));
            int remaining = 3 - (chat == null ? 0 : chat.count());
            AiDecision answer = groq.decide(messages, catalog, profile, remaining);
            // A repeated question should not use up a patient's clarification turn.
            if (remaining > 0 && answer.status() == Status.ASK && repeatsQuestion(answer.text(), messages)) {
                remaining = 0;
                answer = groq.decide(messages, catalog, profile, remaining);
            }
            result = switch (answer.status()) {
                case EMERGENCY -> safety.emergency();
                case INSUFFICIENT -> safety.insufficient();
                case ASK -> remaining > 0 && !answer.text().isBlank()
                        ? new AiDecision(Status.ASK, safety.clean(answer.text()), null) : safety.insufficient();
                case RECOMMEND -> {
                    if (!catalog.containsKey(answer.specialtyId()) || answer.text().isBlank())
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không xác minh được khoa. Hãy thử lại.");
                    name = catalog.get(answer.specialtyId());
                    yield new AiDecision(Status.RECOMMEND, safety.reason(answer.text(), messages, name), answer.specialtyId());
                }
            };
        }
        long id;
        try {
            id = history.append(owner, chat, input, result, name);
        } catch (DuplicateKeyException ex) {
            id = history.previous(owner, input.requestId())
                    .orElseThrow(() -> new ConflictException("Hãy tải lại cuộc trò chuyện."));
        }
        return history.detail(owner, id);
    }

    private static boolean repeatsQuestion(String question, List<Message> messages) {
        Set<String> words = keywords(question);
        for (Message message : messages) {
            if (!message.role().equals("assistant")) continue;
            Set<String> asked = keywords(message.content());
            if (question.strip().equalsIgnoreCase(message.content().strip())) return true;
            // Match reordered lists or a shorter subset of a previously asked question.
            if (!words.isEmpty() && (asked.equals(words) || (words.size() >= 4 && asked.containsAll(words))))
                return true;
        }
        return false;
    }

    private static Set<String> keywords(String text) {
        Set<String> words = new HashSet<>(Arrays.asList(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\d]+")));
        words.removeAll(List.of("", "bạn", "có", "thấy", "bất", "kỳ", "như", "nào", "khác",
                "triệu", "chứng", "không", "hay", "hoặc", "và", "gì", "thêm", "bị"));
        return words;
    }
}
