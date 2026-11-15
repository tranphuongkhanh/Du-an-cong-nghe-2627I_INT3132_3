package org.example.backend.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.util.List;

@Getter @Setter
public class SaveMedicalRecordRequest {
    @Size(max = 10000) private String symptoms;
    @Size(max = 10000) private String diagnosis;
    @Size(max = 10000) private String advice;
    private LocalDate followUpDate;
    private List<Prescription> prescriptions;
    @Getter @Setter public static class Prescription {
        @jakarta.validation.constraints.NotBlank @Size(max = 200) private String drugName;
        @Size(max = 100) private String dosage;
        @Size(max = 100) private String duration;
        @Size(max = 255) private String instruction;
    }
}
