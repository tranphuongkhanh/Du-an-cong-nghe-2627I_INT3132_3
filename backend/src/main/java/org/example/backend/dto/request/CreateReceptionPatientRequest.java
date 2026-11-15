package org.example.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.example.backend.enums.Gender;
import java.time.LocalDate;

@Getter
@Setter
public class CreateReceptionPatientRequest {
    @NotBlank @Size(max = 150) private String fullName;
    @NotNull @PastOrPresent private LocalDate dob;
    private Gender gender;
    @Pattern(regexp = "^$|^0[0-9]{8,11}$") private String phone;
    @Size(max = 255) private String address;
    @Size(max = 20) private String idNumber;
    @Size(max = 20) private String insuranceNo;
}
