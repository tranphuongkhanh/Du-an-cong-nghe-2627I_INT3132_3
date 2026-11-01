package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.Doctor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin chi tiết bác sĩ")
public class DoctorResponse {

    @Schema(description = "ID hồ sơ bác sĩ", example = "1")
    private Long id;

    @Schema(description = "ID tài khoản người dùng", example = "5")
    private Long accountId;

    @Schema(description = "Họ và tên bác sĩ", example = "BS. Nguyễn Văn A")
    private String fullName;

    @Schema(description = "Email liên hệ", example = "doctor.a@hospital.com")
    private String email;

    @Schema(description = "Số điện thoại", example = "+84912345678")
    private String phone;

    @Schema(description = "ID chuyên khoa", example = "2")
    private Long specialtyId;

    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi")
    private String specialtyName;

    @Schema(description = "Số năm kinh nghiệm", example = "10")
    private Short experienceYears;

    @Schema(description = "Tiểu sử / giới thiệu", example = "Bác sĩ chuyên khoa II với 10 năm kinh nghiệm điều trị...")
    private String bio;

    @Schema(description = "Ảnh đại diện", example = "https://example.com/avatar.jpg")
    private String avatarUrl;

    @Schema(description = "Điểm đánh giá trung bình", example = "4.8")
    private BigDecimal ratingAvg;

    @Schema(description = "Số lượt đánh giá", example = "120")
    private Integer ratingCount;

    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active;

    @Schema(description = "Thời điểm tạo hồ sơ", example = "2026-11-01T15:30:00Z")
    private Instant createdAt;

    public static DoctorResponse fromEntity(Doctor doctor) {
        if (doctor == null) {
            return null;
        }
        return DoctorResponse.builder()
                .id(doctor.getId())
                .accountId(doctor.getAccount() != null ? doctor.getAccount().getId() : null)
                .fullName(doctor.getAccount() != null ? doctor.getAccount().getFullName() : null)
                .email(doctor.getAccount() != null ? doctor.getAccount().getEmail() : null)
                .phone(doctor.getAccount() != null ? doctor.getAccount().getPhone() : null)
                .specialtyId(doctor.getSpecialty() != null ? doctor.getSpecialty().getId() : null)
                .specialtyName(doctor.getSpecialty() != null ? doctor.getSpecialty().getName() : null)
                .experienceYears(doctor.getExperienceYears())
                .bio(doctor.getBio())
                .avatarUrl(doctor.getAvatarUrl())
                .ratingAvg(doctor.getRatingAvg())
                .ratingCount(doctor.getRatingCount())
                .active(doctor.getActive())
                .createdAt(doctor.getCreatedAt())
                .build();
    }
}

