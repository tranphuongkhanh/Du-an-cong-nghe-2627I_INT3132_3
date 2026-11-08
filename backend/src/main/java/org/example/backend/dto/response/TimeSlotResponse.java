package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.TimeSlotStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin khung giờ khám (slot)")
public class TimeSlotResponse {

    @Schema(description = "ID slot khám", example = "101")
    private Long id;

    @Schema(description = "ID ca làm việc", example = "12")
    private Long scheduleId;

    @Schema(description = "ID bác sĩ", example = "1")
    private Long doctorId;

    @Schema(description = "Họ tên bác sĩ", example = "BS. Nguyễn Văn A")
    private String doctorName;

    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi")
    private String specialtyName;

    @Schema(description = "Thời gian bắt đầu slot", example = "2026-11-10T08:00:00Z")
    private Instant startTime;

    @Schema(description = "Thời gian kết thúc slot", example = "2026-11-10T08:30:00Z")
    private Instant endTime;

    @Schema(description = "Trạng thái slot (AVAILABLE, HELD, BOOKED, CLOSED)", example = "AVAILABLE")
    private TimeSlotStatus status;

    public static TimeSlotResponse fromEntity(TimeSlot slot) {
        if (slot == null) {
            return null;
        }
        return TimeSlotResponse.builder()
                .id(slot.getId())
                .scheduleId(slot.getSchedule() != null ? slot.getSchedule().getId() : null)
                .doctorId(slot.getDoctor() != null ? slot.getDoctor().getId() : null)
                .doctorName(slot.getDoctor() != null && slot.getDoctor().getAccount() != null
                        ? slot.getDoctor().getAccount().getFullName() : null)
                .specialtyName(slot.getDoctor() != null && slot.getDoctor().getSpecialty() != null
                        ? slot.getDoctor().getSpecialty().getName() : null)
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .status(slot.getStatus())
                .build();
    }
}

