package org.example.backend.service;

import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.PublicWorkScheduleResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.dto.response.TimeSlotResponse;
import org.example.backend.entity.*;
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
import org.example.backend.repository.WorkScheduleRepository;
import org.example.backend.service.impl.DoctorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private SpecialtyRepository specialtyRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private WorkScheduleRepository scheduleRepository;

    @InjectMocks
    private DoctorServiceImpl doctorService;

    private Specialty specialty;
    private Account doctorAccount;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        specialty = Specialty.builder()
                .id(1L)
                .name("Khoa Nhi")
                .active(true)
                .build();

        doctorAccount = Account.builder()
                .id(10L)
                .email("doctor.test@hospital.com")
                .phone("0912345678")
                .fullName("BS. Nguyễn Văn Test")
                .role(Role.DOCTOR)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();

        doctor = Doctor.builder()
                .id(1L)
                .account(doctorAccount)
                .specialty(specialty)
                .experienceYears((short) 8)
                .bio("Chuyên khoa Nhi")
                .active(true)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void publicSchedulesShowDayOffInsteadOfSupersededShifts() {
        LocalDate date = LocalDate.of(2027, 1, 4);
        LocalTime start = LocalTime.of(8, 0);
        LocalTime end = LocalTime.of(12, 0);
        WorkSchedule cancelledShift = WorkSchedule.builder().id(1L).workDate(date)
                .shiftStart(start).shiftEnd(end).build();
        WorkSchedule dayOff = WorkSchedule.builder().id(2L).workDate(date).isDayOff(true)
                .note("Ghi chú nội bộ").build();
        WorkSchedule nextShift = WorkSchedule.builder().id(3L).workDate(date.plusDays(1))
                .shiftStart(start).shiftEnd(end).build();
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));
        when(scheduleRepository.findByDoctorIdAndWorkDateBetweenOrderByWorkDateAscShiftStartAsc(1L, date, date.plusDays(1)))
                .thenReturn(List.of(cancelledShift, dayOff, nextShift));

        assertEquals(List.of(
                new PublicWorkScheduleResponse(2L, date, null, null, true),
                new PublicWorkScheduleResponse(3L, date.plusDays(1), start, end, false)
        ), doctorService.getPublicDoctorSchedules(1L, date, date.plusDays(1)));
    }

    @Test
    void publicSchedulesRejectInactiveDoctors() {
        doctor.setActive(false);
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        assertThrows(ResourceNotFoundException.class, () -> doctorService.getPublicDoctorSchedules(1L, null, null));
        verifyNoInteractions(scheduleRepository);
    }

    @Test
    void publicSchedulesRejectInvalidDateRanges() {
        LocalDate date = LocalDate.of(2027, 1, 4);
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        assertThrows(BadRequestException.class, () -> doctorService.getPublicDoctorSchedules(1L, date, date.minusDays(1)));
        assertThrows(BadRequestException.class, () -> doctorService.getPublicDoctorSchedules(1L, date, date.plusDays(31)));
        verifyNoInteractions(scheduleRepository);
    }

    @Test
    @DisplayName("createDoctor - Thành công - Tạo Account và Doctor trong transaction")
    void createDoctor_Success() {
        CreateDoctorRequest request = CreateDoctorRequest.builder()
                .email("doctor.new@hospital.com")
                .phone("0988776655")
                .password("Password@123")
                .fullName("BS. Lê Văn Mới")
                .specialtyId(1L)
                .experienceYears((short) 5)
                .active(true)
                .build();

        when(accountRepository.existsByEmailIgnoreCase("doctor.new@hospital.com")).thenReturn(false);
        when(accountRepository.existsByPhone("0988776655")).thenReturn(false);
        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty));
        when(passwordEncoder.encode("Password@123")).thenReturn("encodedPassword");
        when(accountRepository.save(any(Account.class))).thenReturn(doctorAccount);
        when(doctorRepository.save(any(Doctor.class))).thenReturn(doctor);

        DoctorResponse response = doctorService.createDoctor(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("BS. Nguyễn Văn Test", response.getFullName());
        assertEquals("Khoa Nhi", response.getSpecialtyName());
        verify(accountRepository).save(any(Account.class));
        verify(doctorRepository).save(any(Doctor.class));
    }

    @Test
    @DisplayName("createDoctor - Email đã tồn tại - Ném ConflictException")
    void createDoctor_DuplicateEmail_ThrowsConflictException() {
        CreateDoctorRequest request = CreateDoctorRequest.builder()
                .email("doctor.test@hospital.com")
                .phone("0988776655")
                .build();

        when(accountRepository.existsByEmailIgnoreCase("doctor.test@hospital.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> doctorService.createDoctor(request));
        verify(doctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("createDoctor - Không tìm thấy chuyên khoa - Ném ResourceNotFoundException")
    void createDoctor_SpecialtyNotFound_ThrowsException() {
        CreateDoctorRequest request = CreateDoctorRequest.builder()
                .email("doctor.new@hospital.com")
                .phone("0988776655")
                .specialtyId(99L)
                .build();

        when(accountRepository.existsByEmailIgnoreCase("doctor.new@hospital.com")).thenReturn(false);
        when(accountRepository.existsByPhone("0988776655")).thenReturn(false);
        when(specialtyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> doctorService.createDoctor(request));
        verify(doctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("getDoctorById - Tìm thấy - Trả về DoctorResponse")
    void getDoctorById_Found_ReturnsResponse() {
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        DoctorResponse response = doctorService.getDoctorById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("BS. Nguyễn Văn Test", response.getFullName());
    }

    @Test
    @DisplayName("updateDoctor - Thành công - Cập nhật thông tin bác sĩ")
    void updateDoctor_Success() {
        UpdateDoctorRequest request = UpdateDoctorRequest.builder()
                .specialtyId(1L)
                .experienceYears((short) 10)
                .bio("Tiểu sử mới")
                .active(true)
                .build();

        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));
        when(specialtyRepository.findById(1L)).thenReturn(Optional.of(specialty));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.updateDoctor(1L, request);

        assertEquals((short) 10, response.getExperienceYears());
        assertEquals("Tiểu sử mới", response.getBio());
    }

    @Test
    @DisplayName("searchPublicDoctors - Thành công - Trả về Page của bác sĩ")
    void searchPublicDoctors_Success() {
        Page<Doctor> page = new PageImpl<>(List.of(doctor));
        when(doctorRepository.searchPublicDoctors(eq(1L), eq("Nguyễn"), any(Pageable.class)))
                .thenReturn(page);

        Page<DoctorResponse> response = doctorService.searchPublicDoctors(1L, "Nguyễn", PageRequest.of(0, 10));

        assertNotNull(response);
        assertEquals(1, response.getContent().size());
        assertEquals("BS. Nguyễn Văn Test", response.getContent().get(0).getFullName());
        assertEquals(1, response.getTotalElements());
    }

    @Test
    @DisplayName("getPublicDoctorById - Thành công khi bác sĩ active")
    void getPublicDoctorById_Success() {
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        DoctorResponse response = doctorService.getPublicDoctorById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("BS. Nguyễn Văn Test", response.getFullName());
    }

    @Test
    @DisplayName("getPublicDoctorById - Ném ResourceNotFoundException khi bác sĩ inactive")
    void getPublicDoctorById_Inactive_ThrowsNotFound() {
        doctor.setActive(false);
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        assertThrows(ResourceNotFoundException.class, () -> doctorService.getPublicDoctorById(1L));
    }

    @Test
    @DisplayName("getAvailableDoctorSlots - Thành công - Trả về danh sách slot còn trống")
    void getAvailableDoctorSlots_Success() {
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        TimeSlot slot = TimeSlot.builder()
                .id(101L)
                .doctor(doctor)
                .startTime(Instant.now().plusSeconds(3600))
                .endTime(Instant.now().plusSeconds(5400))
                .status(TimeSlotStatus.AVAILABLE)
                .build();

        when(timeSlotRepository.findAvailableSlotsByDoctorAndRange(eq(1L), eq(TimeSlotStatus.AVAILABLE), any(Instant.class), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(slot));

        List<TimeSlotResponse> result = doctorService.getAvailableDoctorSlots(1L, LocalDate.now(), LocalDate.now().plusDays(7));

        assertEquals(1, result.size());
        assertEquals(101L, result.get(0).getId());
        assertEquals(TimeSlotStatus.AVAILABLE, result.get(0).getStatus());
    }

    @Test
    @DisplayName("getAvailableDoctorSlots - Ngày to trước ngày from - Ném BadRequestException")
    void getAvailableDoctorSlots_InvalidRange_ThrowsBadRequest() {
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        LocalDate from = LocalDate.now();
        LocalDate to = from.minusDays(1);

        assertThrows(BadRequestException.class, () ->
                doctorService.getAvailableDoctorSlots(1L, from, to));
    }

    @Test
    @DisplayName("getDoctorReviews - Thành công - Trả về đánh giá của bệnh nhân")
    void getDoctorReviews_Success() {
        when(doctorRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(doctor));

        PatientProfile patient = PatientProfile.builder()
                .id(5L)
                .fullName("Bệnh Nhân C")
                .build();

        Appointment appt = Appointment.builder()
                .id(20L)
                .patientProfile(patient)
                .build();

        Review review = Review.builder()
                .id(1L)
                .doctor(doctor)
                .appointment(appt)
                .rating((short) 5)
                .comment("Rất tận tình")
                .createdAt(Instant.now())
                .build();

        Page<Review> reviewPage = new PageImpl<>(List.of(review));
        when(reviewRepository.findByDoctorIdWithDetails(eq(1L), any(Pageable.class))).thenReturn(reviewPage);

        Page<ReviewResponse> result = doctorService.getDoctorReviews(1L, PageRequest.of(0, 10));

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals((short) 5, result.getContent().get(0).getRating());
        assertEquals("Bệnh Nhân C", result.getContent().get(0).getPatientName());
        assertEquals("Rất tận tình", result.getContent().get(0).getComment());
    }
}

