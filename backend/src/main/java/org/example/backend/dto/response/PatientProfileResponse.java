package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.Gender;
import org.example.backend.enums.RelationshipType;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin hồ sơ bệnh nhân (bản thân hoặc người thân)")
public class PatientProfileResponse {

    @Schema(description = "ID hồ sơ bệnh nhân", example = "1")
    private Long id;

    @Schema(description = "ID tài khoản sở hữu hồ sơ", example = "10")
    private Long accountId;

    @Schema(description = "Mối quan hệ với chủ tài khoản (SELF, CHILD, PARENT, SPOUSE, OTHER)", example = "CHILD")
    private RelationshipType relationship;

    @Schema(description = "Họ và tên người bệnh", example = "Nguyễn Văn B")
    private String fullName;

    @Schema(description = "Ngày tháng năm sinh", example = "2015-05-20")
    private LocalDate dob;

    @Schema(description = "Giới tính (MALE, FEMALE, OTHER)", example = "MALE")
    private Gender gender;

    @Schema(description = "Số điện thoại liên hệ", example = "0901234567")
    private String phone;

    @Schema(description = "Địa chỉ liên hệ", example = "Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội")
    private String address;

    @Schema(description = "Số CCCD/CMND", example = "001200001234")
    private String idNumber;

    @Schema(description = "Mã số bảo hiểm y tế", example = "DN4010123456789")
    private String insuranceNo;

    @Schema(description = "Nhóm máu", example = "O+")
    private String bloodType;

    @Schema(description = "Thông tin dị ứng", example = "Dị ứng phấn hoa, kháng sinh penicillin")
    private String allergies;

    @Schema(description = "Tiền sử bệnh lý", example = "Hen phế quản từ nhỏ")
    private String medicalHistory;

    @Schema(description = "Thời điểm tạo hồ sơ", example = "2026-11-01T15:30:00Z")
    private Instant createdAt;

    @Schema(description = "Thời điểm cập nhật hồ sơ gần nhất", example = "2026-11-01T15:30:00Z")
    private Instant updatedAt;

    public static PatientProfileResponse fromEntity(PatientProfile profile) {
        if (profile == null) {
            return null;
        }
        return PatientProfileResponse.builder()
                .id(profile.getId())
                .accountId(profile.getAccount() != null ? profile.getAccount().getId() : null)
                .relationship(profile.getRelationship())
                .fullName(profile.getFullName())
                .dob(profile.getDob())
                .gender(profile.getGender())
                .phone(profile.getPhone())
                .address(profile.getAddress())
                .idNumber(profile.getIdNumber())
                .insuranceNo(profile.getInsuranceNo())
                .bloodType(profile.getBloodType())
                .allergies(profile.getAllergies())
                .medicalHistory(profile.getMedicalHistory())
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }
}

