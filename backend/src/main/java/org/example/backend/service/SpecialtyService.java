package org.example.backend.service;

import org.example.backend.dto.request.CreateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyStatusRequest;
import org.example.backend.dto.response.SpecialtyResponse;

import java.util.List;

public interface SpecialtyService {

    // Public
    List<SpecialtyResponse> getActiveSpecialties(String keyword);

    SpecialtyResponse getActiveSpecialtyById(Long id);

    // Admin
    List<SpecialtyResponse> getAllSpecialties(String keyword, Boolean active);

    SpecialtyResponse getSpecialtyById(Long id);

    SpecialtyResponse createSpecialty(CreateSpecialtyRequest request);

    SpecialtyResponse updateSpecialty(Long id, UpdateSpecialtyRequest request);

    SpecialtyResponse updateSpecialtyStatus(Long id, UpdateSpecialtyStatusRequest request);
}

