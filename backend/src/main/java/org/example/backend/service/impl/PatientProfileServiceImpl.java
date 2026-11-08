package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.dto.request.CreatePatientProfileRequest;
import org.example.backend.dto.request.UpdatePatientProfileRequest;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.RelationshipType;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.MedicalRecordRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.service.PatientProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientProfileServiceImpl implements PatientProfileService {

    private final PatientProfileRepository patientProfileRepository;
    private final AccountRepository accountRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PatientProfileResponse> getMyProfiles(Long accountId) {
        List<PatientProfile> profiles = patientProfileRepository.findAllByAccountIdOrderByIdAsc(accountId);
        return profiles.stream()
                .map(PatientProfileResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PatientProfileResponse getMyProfileById(Long accountId, Long profileId) {
        PatientProfile profile = patientProfileRepository.findByIdAndAccountId(profileId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ với ID: " + profileId));
        return PatientProfileResponse.fromEntity(profile);
    }

    @Override
    @Transactional
    public PatientProfileResponse createProfile(Long accountId, CreatePatientProfileRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với ID: " + accountId));

        if (request.getRelationship() == RelationshipType.SELF) {
            if (patientProfileRepository.existsByAccountIdAndRelationship(accountId, RelationshipType.SELF)) {
                throw new ConflictException("Tài khoản đã có hồ sơ bản thân (SELF)");
            }
        }

        PatientProfile profile = PatientProfile.builder()
                .account(account)
                .relationship(request.getRelationship())
                .fullName(request.getFullName().trim())
                .dob(request.getDob())
                .gender(request.getGender())
                .phone(request.getPhone() != null && !request.getPhone().isBlank() ? request.getPhone().trim() : null)
                .address(request.getAddress() != null && !request.getAddress().isBlank() ? request.getAddress().trim() : null)
                .idNumber(request.getIdNumber() != null && !request.getIdNumber().isBlank() ? request.getIdNumber().trim() : null)
                .insuranceNo(request.getInsuranceNo() != null && !request.getInsuranceNo().isBlank() ? request.getInsuranceNo().trim() : null)
                .bloodType(request.getBloodType() != null && !request.getBloodType().isBlank() ? request.getBloodType().trim() : null)
                .allergies(request.getAllergies())
                .medicalHistory(request.getMedicalHistory())
                .createdBy(account)
                .build();

        PatientProfile savedProfile = patientProfileRepository.save(profile);
        return PatientProfileResponse.fromEntity(savedProfile);
    }

    @Override
    @Transactional
    public PatientProfileResponse updateProfile(Long accountId, Long profileId, UpdatePatientProfileRequest request) {
        PatientProfile profile = patientProfileRepository.findByIdAndAccountId(profileId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ với ID: " + profileId));

        if (request.getRelationship() != null && request.getRelationship() != profile.getRelationship()) {
            if (profile.getRelationship() == RelationshipType.SELF) {
                throw new BadRequestException("Không thể thay đổi mối quan hệ của hồ sơ bản thân (SELF)");
            }
            if (request.getRelationship() == RelationshipType.SELF) {
                if (patientProfileRepository.existsByAccountIdAndRelationship(accountId, RelationshipType.SELF)) {
                    throw new ConflictException("Tài khoản đã có hồ sơ bản thân (SELF)");
                }
            }
            profile.setRelationship(request.getRelationship());
        }

        profile.setFullName(request.getFullName().trim());
        profile.setDob(request.getDob());
        profile.setGender(request.getGender());
        profile.setPhone(request.getPhone() != null && !request.getPhone().isBlank() ? request.getPhone().trim() : null);
        profile.setAddress(request.getAddress() != null && !request.getAddress().isBlank() ? request.getAddress().trim() : null);
        profile.setIdNumber(request.getIdNumber() != null && !request.getIdNumber().isBlank() ? request.getIdNumber().trim() : null);
        profile.setInsuranceNo(request.getInsuranceNo() != null && !request.getInsuranceNo().isBlank() ? request.getInsuranceNo().trim() : null);
        profile.setBloodType(request.getBloodType() != null && !request.getBloodType().isBlank() ? request.getBloodType().trim() : null);
        profile.setAllergies(request.getAllergies());
        profile.setMedicalHistory(request.getMedicalHistory());

        PatientProfile updatedProfile = patientProfileRepository.save(profile);
        return PatientProfileResponse.fromEntity(updatedProfile);
    }

    @Override
    @Transactional
    public void deleteProfile(Long accountId, Long profileId) {
        PatientProfile profile = patientProfileRepository.findByIdAndAccountId(profileId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ với ID: " + profileId));

        if (profile.getRelationship() == RelationshipType.SELF) {
            throw new BadRequestException("Không thể xóa hồ sơ bản thân (SELF)");
        }

        if (appointmentRepository.existsByPatientProfileId(profileId)) {
            throw new ConflictException("Không thể xóa hồ sơ đã có lịch hẹn khám");
        }

        if (medicalRecordRepository.existsByPatientProfileId(profileId)) {
            throw new ConflictException("Không thể xóa hồ sơ đã có bệnh án");
        }

        patientProfileRepository.delete(profile);
    }
}

