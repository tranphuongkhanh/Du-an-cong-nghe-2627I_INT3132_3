package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateReceptionPatientRequest;
import org.example.backend.dto.request.UpdateReceptionPatientRequest;
import org.example.backend.dto.response.ReceptionPatientResponse;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.Account;
import org.example.backend.enums.RelationshipType;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceptionPatientService {
    private final PatientProfileRepository profiles;
    private final AccountRepository accounts;

    @Transactional(readOnly = true)
    public List<ReceptionPatientResponse> search(String query) {
        String keyword = query == null || query.isBlank() ? null : query.trim();
        return profiles.searchProfiles(keyword).stream()
                .map(ReceptionPatientResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ReceptionPatientResponse create(Long receptionistId, CreateReceptionPatientRequest request) {
        Account receptionist = accounts.findById(receptionistId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản lễ tân"));
        PatientProfile profile = PatientProfile.builder()
                .relationship(RelationshipType.OTHER)
                .fullName(request.getFullName().trim())
                .dob(request.getDob())
                .gender(request.getGender())
                .phone(clean(request.getPhone()))
                .address(clean(request.getAddress()))
                .idNumber(clean(request.getIdNumber()))
                .insuranceNo(clean(request.getInsuranceNo()))
                .createdBy(receptionist)
                .build();
        return ReceptionPatientResponse.fromEntity(profiles.save(profile));
    }

    @Transactional(readOnly = true)
    public ReceptionPatientResponse get(Long id) {
        return ReceptionPatientResponse.fromEntity(findWalkInProfile(id));
    }

    @Transactional
    public ReceptionPatientResponse update(Long id, UpdateReceptionPatientRequest request) {
        PatientProfile profile = findWalkInProfile(id);
        profile.setFullName(request.getFullName().trim());
        profile.setDob(request.getDob());
        profile.setGender(request.getGender());
        profile.setPhone(clean(request.getPhone()));
        profile.setAddress(clean(request.getAddress()));
        profile.setIdNumber(clean(request.getIdNumber()));
        profile.setInsuranceNo(clean(request.getInsuranceNo()));
        return ReceptionPatientResponse.fromEntity(profiles.save(profile));
    }

    private PatientProfile findWalkInProfile(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
