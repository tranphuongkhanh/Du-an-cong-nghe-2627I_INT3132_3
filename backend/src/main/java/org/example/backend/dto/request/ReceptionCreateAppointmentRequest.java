package org.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ReceptionCreateAppointmentRequest {
    @NotNull private Long patientProfileId;
    @NotNull private Long slotId;
    @NotNull private Long serviceId;
    @Size(max = 2000) private String reason;
}
