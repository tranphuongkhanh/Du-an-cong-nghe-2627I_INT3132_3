package org.example.backend.dto.response;

import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.Gender;

import java.time.LocalDate;

/** Only administrative fields used by reception, independent of the clinical profile DTO. */
public record ReceptionPatientResponse(
        Long id, Long accountId, String fullName, LocalDate dob, Gender gender,
        String phone, String address, String idNumber, String insuranceNo) {

    public static ReceptionPatientResponse fromEntity(PatientProfile profile) {
        return new ReceptionPatientResponse(profile.getId(),
                profile.getAccount() == null ? null : profile.getAccount().getId(),
                profile.getFullName(), profile.getDob(), profile.getGender(), profile.getPhone(),
                profile.getAddress(), profile.getIdNumber(), profile.getInsuranceNo());
    }
}
