package org.example.backend.service.ai;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.AiAdviceRequest;
import org.example.backend.dto.response.AiAdviceResponse;
import org.example.backend.dto.response.AiAdviceResponse.*;
import org.example.backend.dto.response.AiDecision;
import org.example.backend.dto.response.AiDecision.Status;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AiConversationService {
    private final JdbcTemplate db;
    private final AiAvailabilityService availability;

    public record Conversation(long id, long version, Long profileId, Status status, int count,
                               Long specialtyId, String specialtyName, List<Message> messages) {}

    public List<Summary> list(long owner, int page) {
        return db.query("""
            SELECT c.id, left(m.content, 72) AS title, c.updated_at FROM ai_conversation c
            JOIN ai_message m ON m.conversation_id=c.id AND m.sequence_no=1
            WHERE c.account_id=? ORDER BY c.updated_at DESC, c.id DESC LIMIT 20 OFFSET ?
            """, (rs, i) -> new Summary(rs.getLong(1), rs.getString(2), rs.getTimestamp(3).toInstant()),
            owner, 20L * page);
    }

    public Optional<Long> previous(long owner, UUID requestId) {
        return db.queryForList("SELECT conversation_id FROM ai_message WHERE account_id=? AND request_id=? AND role='user'",
                Long.class, owner, requestId).stream().findFirst();
    }

    public Conversation get(long owner, long id) {
        return db.query("""
            SELECT c.*, m.role, m.content FROM ai_conversation c
            JOIN ai_message m ON m.conversation_id=c.id
            WHERE c.account_id=? AND c.id=? ORDER BY m.sequence_no
            """, rs -> {
            if (!rs.next()) throw missing();
            List<Message> messages = new ArrayList<>();
            Conversation chat = new Conversation(id, rs.getLong("version"), rs.getObject("patient_profile_id", Long.class),
                    Status.valueOf(rs.getString("status")), rs.getInt("follow_up_count"),
                    rs.getObject("specialty_id", Long.class), rs.getString("specialty_name"), messages);
            do {
                messages.add(new Message(rs.getString("role"), rs.getString("content")));
            } while (rs.next());
            return chat;
        }, owner, id);
    }

    public List<Option> options(Conversation chat) {
        return chat.status() == Status.RECOMMEND && chat.specialtyId() != null
                ? availability.earliest(chat.specialtyId()) : List.of();
    }

    public AiAdviceResponse detail(long owner, long id) {
        Conversation chat = get(owner, id);
        return new AiAdviceResponse(id, chat.version(), chat.profileId(), chat.status(), chat.count(),
                chat.specialtyId(), chat.specialtyName(), chat.status() == Status.EMERGENCY,
                chat.messages(), options(chat));
    }

    // Only the final write is transactional. Never keep a DB lock while waiting for Groq.
    @Transactional
    public long append(long owner, Conversation chat, AiAdviceRequest input, AiDecision result, String specialtyName) {
        long id;
        int count = (chat == null ? 0 : chat.count()) + (result.status() == Status.ASK ? 1 : 0);
        if (chat == null) {
            id = db.queryForObject("""
                INSERT INTO ai_conversation(account_id, patient_profile_id, status, follow_up_count,
                                            specialty_id, specialty_name, version)
                VALUES (?, ?, ?, ?, ?, ?, 1) RETURNING id
                """, Long.class, owner, input.profileId(), result.status().name(), count,
                result.specialtyId(), specialtyName);
        } else {
            id = chat.id();
            int updated = db.update("""
                UPDATE ai_conversation SET status=?, follow_up_count=?, specialty_id=?, specialty_name=?,
                  version=version+1, updated_at=now()
                WHERE account_id=? AND id=? AND version=? AND status='ASK'
                  AND patient_profile_id IS NOT DISTINCT FROM ?
                """, result.status().name(), count, result.specialtyId(), specialtyName, owner, id,
                    chat.version(), chat.profileId());
            if (updated != 1) throw new ConflictException("Cuộc trò chuyện đã thay đổi. Hãy mở lại lịch sử.");
        }
        int seq = chat == null ? 1 : chat.messages().size() + 1;
        db.update("""
            INSERT INTO ai_message(conversation_id,account_id,request_id,sequence_no,role,content)
            VALUES (?,?,?,?,'user',?), (?,?,?,?,'assistant',?)
            """, id, owner, input.requestId(), seq, input.symptoms().strip(),
                id, owner, input.requestId(), seq + 1, result.text());
        return id;
    }

    public void delete(long owner, long id) {
        if (db.update("DELETE FROM ai_conversation WHERE account_id=? AND id=?", owner, id) != 1) throw missing();
    }

    private ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Không tìm thấy cuộc trò chuyện.");
    }
}
