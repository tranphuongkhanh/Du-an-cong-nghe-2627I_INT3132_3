package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.WorkSchedule;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter @Builder
public class WorkScheduleResponse {
    private Long id;
    private LocalDate workDate;
    private LocalTime shiftStart;
    private LocalTime shiftEnd;
    private Short slotMinutes;
    private Boolean dayOff;
    private String note;

    public static WorkScheduleResponse fromEntity(WorkSchedule schedule) {
        return WorkScheduleResponse.builder().id(schedule.getId()).workDate(schedule.getWorkDate())
                .shiftStart(schedule.getShiftStart()).shiftEnd(schedule.getShiftEnd())
                .slotMinutes(schedule.getSlotMinutes()).dayOff(schedule.getIsDayOff()).note(schedule.getNote()).build();
    }
}
