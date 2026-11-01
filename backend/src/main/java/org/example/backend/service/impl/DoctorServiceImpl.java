package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.Doctor;
import org.example.backend.entity.Specialty;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.SpecialtyRepository;
import org.example.backend.service.DoctorService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final AccountRepository accountRepository;
    private final SpecialtyRepository specialtyRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public DoctorResponse createDoctor(CreateDoctorRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String phone = request.getPhone().trim();

        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email đã được sử dụng trong hệ thống");
        }
        if (accountRepository.existsByPhone(phone)) {
            throw new ConflictException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        Specialty specialty = specialtyRepository.findById(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

        // 1. Tạo tài khoản bác sĩ (role DOCTOR, status ACTIVE, emailVerified = true)
        Account account = Account.builder()
                .email(email)
                .phone(phone)
                .fullName(request.getFullName().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.DOCTOR)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        Account savedAccount = accountRepository.save(account);

        // 2. Tạo hồ sơ bác sĩ
        Doctor doctor = Doctor.builder()
                .account(savedAccount)
                .specialty(specialty)
                .experienceYears(request.getExperienceYears())
                .bio(request.getBio())
                .avatarUrl(request.getAvatarUrl())
                .active(request.getActive() != null ? request.getActive() : true)
                .ratingAvg(null)
                .ratingCount(0)
                .build();
        Doctor savedDoctor = doctorRepository.save(doctor);

        return DoctorResponse.fromEntity(savedDoctor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAllDoctors(Long specialtyId, String keyword, Boolean active) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Doctor> doctors;

        if (trimmedKeyword != null) {
            if (specialtyId != null) {
                if (active != null) {
                    doctors = doctorRepository.searchBySpecialtyIdAndKeywordAndActiveWithDetailsOrderByIdDesc(specialtyId, trimmedKeyword, active);
                } else {
                    doctors = doctorRepository.searchBySpecialtyIdAndKeywordWithDetailsOrderByIdDesc(specialtyId, trimmedKeyword);
                }
            } else {
                if (active != null) {
                    doctors = doctorRepository.searchByKeywordAndActiveWithDetailsOrderByIdDesc(trimmedKeyword, active);
                } else {
                    doctors = doctorRepository.searchByKeywordWithDetailsOrderByIdDesc(trimmedKeyword);
                }
            }
        } else {
            if (specialtyId != null) {
                if (active != null) {
                    doctors = doctorRepository.findBySpecialtyIdAndActiveWithDetailsOrderByIdDesc(specialtyId, active);
                } else {
                    doctors = doctorRepository.findBySpecialtyIdWithDetailsOrderByIdDesc(specialtyId);
                }
            } else {
                if (active != null) {
                    doctors = doctorRepository.findByActiveWithDetailsOrderByIdDesc(active);
                } else {
                    doctors = doctorRepository.findAllWithDetailsOrderByIdDesc();
                }
            }
        }

        return doctors.stream()
                .map(DoctorResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(Long id) {
        Doctor doctor = doctorRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + id));
        return DoctorResponse.fromEntity(doctor);
    }

    @Override
    @Transactional
    public DoctorResponse updateDoctor(Long id, UpdateDoctorRequest request) {
        Doctor doctor = doctorRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + id));

        Specialty specialty = specialtyRepository.findById(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

        doctor.setSpecialty(specialty);
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setBio(request.getBio());
        doctor.setAvatarUrl(request.getAvatarUrl());
        if (request.getActive() != null) {
            doctor.setActive(request.getActive());
        }

        if (request.getFullName() != null && !request.getFullName().trim().isEmpty()) {
            doctor.getAccount().setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
            String newPhone = request.getPhone().trim();
            if (!newPhone.equals(doctor.getAccount().getPhone()) && accountRepository.existsByPhone(newPhone)) {
                throw new ConflictException("Số điện thoại đã được sử dụng trong hệ thống");
            }
            doctor.getAccount().setPhone(newPhone);
        }

        accountRepository.save(doctor.getAccount());
        Doctor updatedDoctor = doctorRepository.save(doctor);
        return DoctorResponse.fromEntity(updatedDoctor);
    }
}

