package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorProfessionalRequest;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.dto.response.TimeSlotResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.Doctor;
import org.example.backend.entity.Review;
import org.example.backend.entity.Specialty;
import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.ReviewRepository;
import org.example.backend.repository.SpecialtyRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.example.backend.service.DoctorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final AccountRepository accountRepository;
    private final SpecialtyRepository specialtyRepository;
    private final PasswordEncoder passwordEncoder;
    private final TimeSlotRepository timeSlotRepository;
    private final ReviewRepository reviewRepository;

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
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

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
                    doctors = doctorRepository.searchBySpecialtyIdAndKeywordAndActiveWithDetailsOrderByIdDesc(
                            specialtyId, trimmedKeyword, active);
                } else {
                    doctors = doctorRepository.searchBySpecialtyIdAndKeywordWithDetailsOrderByIdDesc(specialtyId,
                            trimmedKeyword);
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
    @Transactional(readOnly = true)
    public DoctorResponse getMyProfessionalProfile(Long accountId) {
        Doctor doctor = doctorRepository.findByAccountIdWithDetails(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        return DoctorResponse.fromEntity(doctor);
    }

    @Override
    @Transactional
    public DoctorResponse updateMyProfessionalProfile(Long accountId, UpdateDoctorProfessionalRequest request) {
        Doctor doctor = doctorRepository.findByAccountIdWithDetails(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        Specialty specialty = specialtyRepository.findByIdAndActiveTrue(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyên khoa đang hoạt động"));
        doctor.setSpecialty(specialty);
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setBio(request.getBio());
        doctor.setAvatarUrl(request.getAvatarUrl());
        return DoctorResponse.fromEntity(doctorRepository.save(doctor));
    }

    @Override
    @Transactional
    public DoctorResponse updateDoctor(Long id, UpdateDoctorRequest request) {
        Doctor doctor = doctorRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + id));

        Specialty specialty = specialtyRepository.findById(request.getSpecialtyId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy chuyên khoa với ID: " + request.getSpecialtyId()));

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

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorResponse> searchPublicDoctors(Long specialtyId, String q, Pageable pageable) {
        String trimmedKeyword = (q != null && !q.trim().isEmpty()) ? q.trim() : null;
        Page<Doctor> doctors = doctorRepository.searchPublicDoctors(specialtyId, trimmedKeyword, pageable);
        return doctors.map(DoctorResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getPublicDoctorById(Long id) {
        Doctor doctor = doctorRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + id));

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + id);
        }
        return DoctorResponse.fromEntity(doctor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAvailableDoctorSlots(Long doctorId, LocalDate from, LocalDate to) {
        Doctor doctor = doctorRepository.findByIdWithDetails(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + doctorId));

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + doctorId);
        }

        ZoneId zoneId = ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate effectiveFrom = (from != null) ? from : LocalDate.now(zoneId);
        LocalDate effectiveTo = (to != null) ? to : effectiveFrom.plusDays(14);

        if (effectiveTo.isBefore(effectiveFrom)) {
            throw new BadRequestException("Ngày kết thúc (to) phải sau hoặc bằng ngày bắt đầu (from)");
        }

        Instant now = Instant.now();
        Instant fromTime = effectiveFrom.atStartOfDay(zoneId).toInstant();
        Instant toTime = effectiveTo.atTime(LocalTime.MAX).atZone(zoneId).toInstant();
        Instant searchFrom = fromTime.isAfter(now) ? fromTime : now;

        List<TimeSlot> slots = timeSlotRepository.findAvailableSlotsByDoctorAndRange(
                doctorId, TimeSlotStatus.AVAILABLE, now, searchFrom, toTime);

        return slots.stream()
                .map(TimeSlotResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> getDoctorReviews(Long doctorId, Pageable pageable) {
        Doctor doctor = doctorRepository.findByIdWithDetails(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + doctorId));

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new ResourceNotFoundException("Không tìm thấy bác sĩ với ID: " + doctorId);
        }

        Page<Review> reviews = reviewRepository.findByDoctorIdWithDetails(doctorId, pageable);
        return reviews.map(ReviewResponse::fromEntity);
    }
}
