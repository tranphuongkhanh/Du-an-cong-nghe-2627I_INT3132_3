package org.example.backend.service;

import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.response.DoctorResponse;

import java.util.List;

public interface DoctorService {

    DoctorResponse createDoctor(CreateDoctorRequest request);

    List<DoctorResponse> getAllDoctors(Long specialtyId, String keyword, Boolean active);

    DoctorResponse getDoctorById(Long id);

    DoctorResponse updateDoctor(Long id, UpdateDoctorRequest request);
}

