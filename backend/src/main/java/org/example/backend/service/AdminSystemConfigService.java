package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.UpdateSystemConfigRequest;
import org.example.backend.dto.response.SystemConfigResponse;
import org.example.backend.entity.SystemConfig;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.SystemConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminSystemConfigService {
    private static final Set<String> INTEGER_KEYS = Set.of("cancel_deadline_hours", "reschedule_deadline_hours", "slot_hold_minutes", "refund_full_hours", "refund_partial_percent");
    private static final Set<String> ALLOWED_KEYS = Set.of("reminder_hours_before", "cancel_deadline_hours", "reschedule_deadline_hours", "slot_hold_minutes", "refund_full_hours", "refund_partial_percent");
    private final SystemConfigRepository configs;
    private final AccountRepository accounts;

    @Transactional(readOnly = true)
    public List<SystemConfigResponse> list() {
        return configs.findAllByOrderByConfigKeyAsc().stream().map(SystemConfigResponse::fromEntity).toList();
    }

    @Transactional
    public SystemConfigResponse update(Long adminId, String key, UpdateSystemConfigRequest request) {
        if (!ALLOWED_KEYS.contains(key)) throw new ResourceNotFoundException("Không tìm thấy cấu hình: " + key);
        String value = request.getConfigValue().trim();
        validate(key, value);
        SystemConfig config = configs.findById(key).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cấu hình: " + key));
        config.setConfigValue(value);
        config.setUpdatedBy(accounts.getReferenceById(adminId));
        return SystemConfigResponse.fromEntity(config);
    }

    private void validate(String key, String value) {
        if ("reminder_hours_before".equals(key)) {
            String[] values = value.split(",", -1);
            if (values.length == 0 || values.length > 10) throw new BadRequestException("Cần nhập từ 1 đến 10 mốc nhắc, cách nhau bằng dấu phẩy");
            Set<Integer> unique = new java.util.HashSet<>();
            for (String item : values) {
                int hours = parseInteger(key, item.trim());
                if (hours < 1 || hours > 8760 || !unique.add(hours))
                    throw new BadRequestException("Mỗi mốc nhắc phải duy nhất và nằm trong khoảng 1 đến 8760 giờ");
            }
            return;
        }
        int number = parseInteger(key, value);
        if ("refund_partial_percent".equals(key)) {
            if (number < 0 || number > 100) throw new BadRequestException("Tỷ lệ hoàn phải nằm trong khoảng 0 đến 100");
        } else if ("slot_hold_minutes".equals(key)) {
            if (number < 1 || number > 120) throw new BadRequestException("Thời gian giữ slot phải nằm trong khoảng 1 đến 120 phút");
        } else {
            int min = "refund_full_hours".equals(key) ? 0 : 0;
            if (!INTEGER_KEYS.contains(key) || number < min || number > 8760)
                throw new BadRequestException("Giá trị cấu hình phải là số nguyên trong khoảng hợp lệ");
        }
    }

    private int parseInteger(String key, String value) {
        try { return Integer.parseInt(value); }
        catch (NumberFormatException e) { throw new BadRequestException("Giá trị của " + key + " phải là số nguyên"); }
    }
}
