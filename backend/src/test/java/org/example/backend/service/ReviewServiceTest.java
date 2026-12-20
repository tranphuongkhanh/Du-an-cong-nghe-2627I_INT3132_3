package org.example.backend.service;

import org.example.backend.dto.request.CreateReviewRequest;
import org.example.backend.entity.Appointment;
import org.example.backend.entity.Doctor;
import org.example.backend.entity.Review;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewServiceTest {
    @Test
    void submittingReviewRecalculatesPreviouslyStaleDoctorStatistics() {
        var reviews = mock(ReviewRepository.class);
        var appointments = mock(AppointmentRepository.class);
        var doctors = mock(DoctorRepository.class);
        var doctor = Doctor.builder().id(2L).ratingCount(0).build();
        var appointment = Appointment.builder().id(3L).doctor(doctor)
                .status(AppointmentStatus.COMPLETED).build();
        when(appointments.findOwnedForReview(3L, 1L)).thenReturn(Optional.of(appointment));
        when(doctors.findByIdForUpdate(2L)).thenReturn(Optional.of(doctor));
        when(reviews.saveAndFlush(any(Review.class))).thenAnswer(call -> call.getArgument(0));
        when(reviews.countByDoctorId(2L)).thenReturn(3L);
        when(reviews.averageRating(2L)).thenReturn(4.333333);
        var request = new CreateReviewRequest();
        request.setRating((short) 5);

        new ReviewService(reviews, appointments, doctors).create(1L, 3L, request);

        assertEquals(3, doctor.getRatingCount());
        assertEquals(new BigDecimal("4.3"), doctor.getRatingAvg());
    }
}
