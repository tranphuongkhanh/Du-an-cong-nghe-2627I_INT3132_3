package org.example.backend.service;

import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorProfessionalRequest;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.PublicWorkScheduleResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.dto.response.TimeSlotResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface DoctorService {

    DoctorResponse createDoctor(CreateDoctorRequest request);

    Page<DoctorResponse> getAllDoctors(Long specialtyId, String keyword, Boolean active, Pageable pageable);

    DoctorResponse getDoctorById(Long id);

    DoctorResponse getMyProfessionalProfile(Long accountId);

    DoctorResponse updateMyProfessionalProfile(Long accountId, UpdateDoctorProfessionalRequest request);

    DoctorResponse updateDoctor(Long id, UpdateDoctorRequest request);

    Page<DoctorResponse> searchPublicDoctors(Long specialtyId, String q, Pageable pageable);

    DoctorResponse getPublicDoctorById(Long id);

    List<PublicWorkScheduleResponse> getPublicDoctorSchedules(Long doctorId, LocalDate from, LocalDate to);

    List<TimeSlotResponse> getAvailableDoctorSlots(Long doctorId, LocalDate from, LocalDate to);

    Page<ReviewResponse> getDoctorReviews(Long doctorId, Pageable pageable);
}
