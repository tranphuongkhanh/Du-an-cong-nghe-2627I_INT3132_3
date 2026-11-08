package org.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateAppointmentRequest {
    @NotNull private Long profileId;
    @NotNull private Long slotId;
    @NotNull private Long serviceId;
    @Size(max = 2000) private String reason;
}
