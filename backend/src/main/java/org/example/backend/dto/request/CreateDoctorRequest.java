package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo tài khoản và hồ sơ bác sĩ")
public class CreateDoctorRequest {

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Schema(description = "Email đăng nhập và liên hệ của bác sĩ", example = "doctor.a@hospital.com")
    private String email;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^\\+[0-9]{8,15}$", message = "Số điện thoại phải có định dạng quốc tế, ví dụ +84912345678")
    @Schema(description = "Số điện thoại liên hệ", example = "+84912345678")
    private String phone;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 50, message = "Mật khẩu phải từ 6 đến 50 ký tự")
    @Schema(description = "Mật khẩu khởi tạo", example = "Password@123")
    private String password;

    @NotBlank(message = "Họ và tên bác sĩ không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    @Schema(description = "Họ và tên bác sĩ", example = "BS. Nguyễn Văn A")
    private String fullName;

    @NotNull(message = "Chuyên khoa không được để trống")
    @Schema(description = "ID của chuyên khoa mà bác sĩ phụ trách", example = "1")
    private Long specialtyId;

    @Min(value = 0, message = "Số năm kinh nghiệm không thể âm")
    @Schema(description = "Số năm kinh nghiệm", example = "10")
    private Short experienceYears;

    @Schema(description = "Tiểu sử / giới thiệu chuyên môn", example = "Bác sĩ chuyên khoa II giàu kinh nghiệm trong lĩnh vực Nhi khoa...")
    private String bio;

    @Schema(description = "URL ảnh đại diện", example = "https://example.com/avatar.jpg")
    private String avatarUrl;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active = true;
}

