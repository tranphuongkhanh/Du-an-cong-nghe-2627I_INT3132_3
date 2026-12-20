package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.repository.TimeSlotRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TimeSlotAvailability {
    private final TimeSlotRepository slots;

    public void requireWorkingDay(TimeSlot slot) {
        if (slots.isOnDayOff(slot.getId())) {
            throw new ConflictException("Bác sĩ đã đăng ký nghỉ ngày này. Vui lòng chọn ngày khác.");
        }
    }

    public void release(TimeSlot slot) {
        slot.setStatus(slots.isOnDayOff(slot.getId()) ? TimeSlotStatus.CLOSED : TimeSlotStatus.AVAILABLE);
    }
}
