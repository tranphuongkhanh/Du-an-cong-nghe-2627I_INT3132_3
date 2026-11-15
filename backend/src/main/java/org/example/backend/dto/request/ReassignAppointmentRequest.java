package org.example.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReassignAppointmentRequest {
    @NotNull private Long newDoctorId;
    @NotNull private Long newSlotId;
}
