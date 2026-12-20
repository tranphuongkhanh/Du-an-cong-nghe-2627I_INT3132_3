package org.example.backend.dto.response;

import org.example.backend.entity.WorkSchedule;

import java.time.LocalDate;
import java.time.LocalTime;

public record PublicWorkScheduleResponse(Long id, LocalDate workDate, LocalTime shiftStart,
                                         LocalTime shiftEnd, boolean dayOff) {
    public static PublicWorkScheduleResponse fromEntity(WorkSchedule schedule) {
        return new PublicWorkScheduleResponse(schedule.getId(), schedule.getWorkDate(),
                schedule.getShiftStart(), schedule.getShiftEnd(), Boolean.TRUE.equals(schedule.getIsDayOff()));
    }
}
