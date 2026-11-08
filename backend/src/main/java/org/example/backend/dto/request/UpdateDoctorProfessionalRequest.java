package org.example.backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateDoctorProfessionalRequest {
    @NotNull private Long specialtyId;
    @Min(0) private Short experienceYears;
    @Size(max = 10000) private String bio;
    @Size(max = 500) private String avatarUrl;
}
