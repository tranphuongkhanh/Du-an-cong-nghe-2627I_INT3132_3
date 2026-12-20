package org.example.backend.dto.request;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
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
    @Positive(message = "Cân nặng phải lớn hơn 0")
    @Digits(integer = 3, fraction = 3, message = "Cân nặng tối đa 999,999 kg và có tối đa 3 chữ số thập phân")
    private BigDecimal weightKg;
    @Pattern(regexp = "[NHC]", message = "Loại đơn thuốc không hợp lệ")
    private String prescriptionType;
    @jakarta.validation.Valid
    private List<Prescription> prescriptions;
    @Getter @Setter public static class Prescription {
        @jakarta.validation.constraints.NotBlank @Size(max = 200) private String drugName;
        @Size(max = 100) private String dosage;
        @jakarta.validation.constraints.Positive private Integer quantity;
        @Size(max = 50) private String unit;
        @Size(max = 100) private String duration;
        @Size(max = 255) private String instruction;
    }
}
