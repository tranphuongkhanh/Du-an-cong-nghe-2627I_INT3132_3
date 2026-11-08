package org.example.backend.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CancelAppointmentRequest {
    @Size(max = 255) private String reason;
}
