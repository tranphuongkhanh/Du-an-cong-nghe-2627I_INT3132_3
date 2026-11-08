package org.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class RescheduleAppointmentRequest {
    @NotNull private Long slotId;
}
