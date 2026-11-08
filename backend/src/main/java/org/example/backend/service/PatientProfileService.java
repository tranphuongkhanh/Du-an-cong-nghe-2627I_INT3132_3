package org.example.backend.service;

import org.example.backend.dto.request.CreatePatientProfileRequest;
import org.example.backend.dto.request.UpdatePatientProfileRequest;
import org.example.backend.dto.response.PatientProfileResponse;

import java.util.List;

public interface PatientProfileService {

    List<PatientProfileResponse> getMyProfiles(Long accountId);

    PatientProfileResponse getMyProfileById(Long accountId, Long profileId);

    PatientProfileResponse createProfile(Long accountId, CreatePatientProfileRequest request);

    PatientProfileResponse updateProfile(Long accountId, Long profileId, UpdatePatientProfileRequest request);

    void deleteProfile(Long accountId, Long profileId);
}

