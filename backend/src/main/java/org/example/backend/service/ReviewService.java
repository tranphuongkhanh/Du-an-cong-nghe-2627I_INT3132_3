package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateReviewRequest;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.entity.Review;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.DoctorRepository;
import org.example.backend.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;

    @Transactional
    public ReviewResponse create(Long accountId, Long appointmentId, CreateReviewRequest request) {
        var appointment = appointmentRepository.findOwnedForReview(appointmentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ConflictException("Chỉ có thể đánh giá sau khi lịch khám hoàn tất");
        }
        var doctor = doctorRepository.findByIdForUpdate(appointment.getDoctor().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bác sĩ"));
        if (reviewRepository.existsByAppointmentId(appointmentId)) {
            throw new ConflictException("Lịch hẹn này đã được đánh giá");
        }

        String comment = request.getComment() == null || request.getComment().isBlank()
                ? null
                : request.getComment().trim();
        Review review = Review.builder()
                .appointment(appointment)
                .doctor(appointment.getDoctor())
                .rating(request.getRating())
                .comment(comment)
                .build();

        var saved = reviewRepository.saveAndFlush(review);
        doctor.setRatingCount(Math.toIntExact(reviewRepository.countByDoctorId(doctor.getId())));
        doctor.setRatingAvg(java.math.BigDecimal.valueOf(reviewRepository.averageRating(doctor.getId()))
                .setScale(1, java.math.RoundingMode.HALF_UP));
        return ReviewResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> listForDoctor(Long accountId, Pageable pageable) {
        var doctor = doctorRepository.findByAccountIdWithDetails(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bác sĩ"));
        return reviewRepository.findByDoctorIdWithDetails(doctor.getId(), pageable)
                .map(ReviewResponse::fromEntity);
    }
}
