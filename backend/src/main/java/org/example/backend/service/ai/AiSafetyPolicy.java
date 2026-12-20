package org.example.backend.service.ai;

import org.example.backend.dto.response.AiDecision;
import org.example.backend.dto.response.AiAdviceResponse.Message;
import org.example.backend.dto.response.AiDecision.Status;
import org.springframework.stereotype.Component;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

@Component
public class AiSafetyPolicy {
    // A small demo safeguard, not an exhaustive clinical screening tool.
    private static final Pattern URGENT = Pattern.compile(
        "\\b(dot ngot (bi )?(kho noi|noi kho|noi ngong|yeu|liet|meo mieng)|" +
        "kho tho (nang|du doi)|khong tho duoc|ngung tho|bat tinh|mat y thuc|" +
        "dau (that )?nguc (du doi|kem kho tho)|chay mau khong cam|soc phan ve|co giat)\\b");
    private static final Pattern CONTACT = Pattern.compile(
        "(?iu)[\\w.+-]+@[\\w.-]+|(?:\\+?\\d[ .()-]*){8,}|(?:họ tên|họ và tên|địa chỉ|tên tôi là|tôi tên|tên em là|cccd|sđt)\\s*:?[^,;\\n]*");

    public boolean urgent(String text) {
        String normalized = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replaceAll("[^a-z0-9]+", " ");
        return URGENT.matcher(normalized).find();
    }

    public String clean(String text) {
        if (text == null) return "";
        return CONTACT.matcher(text).replaceAll("[đã ẩn]").strip();
    }

    // Only quote short phrases from the current patient's own messages.
    public String reason(String text, List<Message> messages, String specialty) {
        String symptoms = Arrays.stream(text.split("\\|"))
                .map(s -> s.strip().toLowerCase(Locale.ROOT))
                .filter(s -> s.length() >= 3 && s.length() <= 48 && s.matches("[\\p{L}\\p{M} ]+"))
                .filter(s -> messages.stream().anyMatch(m -> m.role().equals("user")
                        && m.content().toLowerCase(Locale.ROOT).contains(s)))
                .distinct().limit(3).collect(Collectors.joining(", "));
        return symptoms.isEmpty() ? "Dựa trên mô tả của bạn, chuyên khoa gợi ý là " + specialty + "."
                : "Với triệu chứng " + symptoms + ", bạn có thể chọn " + specialty + ".";
    }

    public AiDecision emergency() {
        return new AiDecision(Status.EMERGENCY,
            "Có dấu hiệu có thể cần cấp cứu. Nếu đây là tình huống thật tại Việt Nam, hãy dùng điện thoại gọi 115 ngay. Đừng chờ lịch khám.", null);
    }

    public AiDecision insufficient() {
        return new AiDecision(Status.INSUFFICIENT,
            "Chưa đủ thông tin để gợi ý chuyên khoa. Bạn nên liên hệ nhân viên y tế để được hướng dẫn.", null);
    }
}
