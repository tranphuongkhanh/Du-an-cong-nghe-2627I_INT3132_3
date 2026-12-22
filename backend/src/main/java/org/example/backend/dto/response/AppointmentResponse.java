package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.Appointment;
import org.example.backend.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Getter @Builder(toBuilder = true)
public class AppointmentResponse {
    private Long id;
    private Long profileId;
    private String patientName;
    private Long doctorId;
    private String doctorName;
    private Long serviceId;
    private String serviceName;
    private Long slotId;
    private Instant startTime;
    private Instant endTime;
    private AppointmentStatus status;
    private String reason;
    private BigDecimal fee;
    private Integer queueNumber;
    private Instant createdAt;
    private Instant holdExpiresAt;
    private Instant cancelUntil;
    private Instant rescheduleUntil;
    private boolean paymentTimedOut;
    private boolean reviewed;

    public static AppointmentResponse fromEntity(Appointment a) {
        return AppointmentResponse.builder().id(a.getId()).profileId(a.getPatientProfile().getId())
                .patientName(a.getPatientProfile().getFullName()).doctorId(a.getDoctor().getId())
                .doctorName(a.getDoctor().getAccount().getFullName()).serviceId(a.getService().getId())
                .serviceName(a.getService().getName()).slotId(a.getSlot().getId())
                .startTime(a.getSlot().getStartTime()).endTime(a.getSlot().getEndTime())
                .status(a.getStatus()).reason(a.getReason()).fee(a.getFee()).queueNumber(a.getQueueNumber()).createdAt(a.getCreatedAt())
                .holdExpiresAt(a.getStatus() == AppointmentStatus.PENDING ? a.getHoldExpiresAt() : null)
                .paymentTimedOut(a.getStatus() == AppointmentStatus.CANCELLED && Appointment.PAYMENT_TIMEOUT.equals(a.getCancelReason()))
                .build();
    }
}
