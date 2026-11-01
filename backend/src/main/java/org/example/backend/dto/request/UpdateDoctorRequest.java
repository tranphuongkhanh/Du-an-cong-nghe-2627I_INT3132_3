package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu cập nhật hồ sơ bác sĩ")
public class UpdateDoctorRequest {

    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    @Schema(description = "Họ và tên bác sĩ", example = "BS. Nguyễn Văn A")
    private String fullName;

    @Pattern(regexp = "^\\+[0-9]{8,15}$", message = "Số điện thoại phải có định dạng quốc tế, ví dụ +84912345678")
    @Schema(description = "Số điện thoại liên hệ", example = "+84912345678")
    private String phone;

    @NotNull(message = "Chuyên khoa không được để trống")
    @Schema(description = "ID của chuyên khoa mà bác sĩ phụ trách", example = "1")
    private Long specialtyId;

    @Min(value = 0, message = "Số năm kinh nghiệm không thể âm")
    @Schema(description = "Số năm kinh nghiệm", example = "12")
    private Short experienceYears;

    @Schema(description = "Tiểu sử / giới thiệu chuyên môn", example = "Bác sĩ chuyên khoa II giàu kinh nghiệm trong lĩnh vực Nhi khoa...")
    private String bio;

    @Schema(description = "URL ảnh đại diện", example = "https://example.com/avatar.jpg")
    private String avatarUrl;

    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active;
}
