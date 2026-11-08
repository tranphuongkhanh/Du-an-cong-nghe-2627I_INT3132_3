package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.Review;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin đánh giá của bệnh nhân")
public class ReviewResponse {

    @Schema(description = "ID đánh giá", example = "1")
    private Long id;

    @Schema(description = "ID lịch hẹn liên quan", example = "10")
    private Long appointmentId;

    @Schema(description = "Tên bệnh nhân đánh giá", example = "Nguyễn Văn B")
    private String patientName;

    @Schema(description = "Số sao đánh giá (1 đến 5)", example = "5")
    private Short rating;

    @Schema(description = "Nội dung nhận xét", example = "Bác sĩ khám rất tận tâm và giải thích chi tiết.")
    private String comment;

    @Schema(description = "Thời điểm gửi đánh giá", example = "2026-11-01T15:30:00Z")
    private Instant createdAt;

    public static ReviewResponse fromEntity(Review review) {
        if (review == null) {
            return null;
        }
        String patientName = null;
        if (review.getAppointment() != null) {
            if (review.getAppointment().getPatientProfile() != null) {
                patientName = review.getAppointment().getPatientProfile().getFullName();
            } else if (review.getAppointment().getBookedBy() != null) {
                patientName = review.getAppointment().getBookedBy().getFullName();
            }
        }

        return ReviewResponse.builder()
                .id(review.getId())
                .appointmentId(review.getAppointment() != null ? review.getAppointment().getId() : null)
                .patientName(patientName)
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}

