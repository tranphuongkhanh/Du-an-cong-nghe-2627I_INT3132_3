package org.example.backend.controller;

import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.dto.response.TimeSlotResponse;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.service.DoctorService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorControllerTest {

    @Mock
    private DoctorService doctorService;

    @InjectMocks
    private DoctorController doctorController;

    private DoctorResponse sampleDoctor;

    @BeforeEach
    void setUp() {
        sampleDoctor = DoctorResponse.builder()
                .id(1L)
                .fullName("BS. Nguyễn Văn A")
                .specialtyId(2L)
                .specialtyName("Khoa Nhi")
                .ratingAvg(BigDecimal.valueOf(4.8))
                .ratingCount(15)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("searchDoctors - Trả về 200 OK kèm phân trang danh sách bác sĩ")
    void searchDoctors_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<DoctorResponse> pageResponse = new PageImpl<>(List.of(sampleDoctor), pageable, 1);

        when(doctorService.searchPublicDoctors(eq(2L), eq("Nguyễn"), eq(pageable)))
                .thenReturn(pageResponse);

        ResponseEntity<ApiResponse<Page<DoctorResponse>>> response =
                doctorController.searchDoctors(2L, "Nguyễn", pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertEquals(1, response.getBody().getData().getContent().size());
        assertEquals("BS. Nguyễn Văn A", response.getBody().getData().getContent().get(0).getFullName());
    }

    @Test
    @DisplayName("getDoctorProfile - Trả về 200 OK kèm hồ sơ nghề nghiệp bác sĩ")
    void getDoctorProfile_Success() {
        when(doctorService.getPublicDoctorById(1L)).thenReturn(sampleDoctor);

        ResponseEntity<ApiResponse<DoctorResponse>> response = doctorController.getDoctorProfile(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("BS. Nguyễn Văn A", response.getBody().getData().getFullName());
    }

    @Test
    @DisplayName("getDoctorAvailableSlots - Trả về 200 OK kèm danh sách slot trống")
    void getDoctorAvailableSlots_Success() {
        TimeSlotResponse slotResponse = TimeSlotResponse.builder()
                .id(101L)
                .doctorId(1L)
                .startTime(Instant.now().plusSeconds(3600))
                .endTime(Instant.now().plusSeconds(5400))
                .status(TimeSlotStatus.AVAILABLE)
                .build();

        LocalDate from = LocalDate.now();
        LocalDate to = from.plusDays(7);

        when(doctorService.getAvailableDoctorSlots(1L, from, to)).thenReturn(List.of(slotResponse));

        ResponseEntity<ApiResponse<List<TimeSlotResponse>>> response =
                doctorController.getDoctorAvailableSlots(1L, from, to);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getData().size());
        assertEquals(101L, response.getBody().getData().get(0).getId());
    }

    @Test
    @DisplayName("getDoctorReviews - Trả về 200 OK kèm đánh giá phân trang")
    void getDoctorReviews_Success() {
        ReviewResponse reviewResponse = ReviewResponse.builder()
                .id(1L)
                .patientName("Bệnh Nhân B")
                .rating((short) 5)
                .comment("Bác sĩ rất nhiệt tình")
                .createdAt(Instant.now())
                .build();

        Pageable pageable = PageRequest.of(0, 10);
        Page<ReviewResponse> pageResponse = new PageImpl<>(List.of(reviewResponse), pageable, 1);

        when(doctorService.getDoctorReviews(1L, pageable)).thenReturn(pageResponse);

        ResponseEntity<ApiResponse<Page<ReviewResponse>>> response =
                doctorController.getDoctorReviews(1L, pageable);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getData().getContent().size());
        assertEquals((short) 5, response.getBody().getData().getContent().get(0).getRating());
    }
}

