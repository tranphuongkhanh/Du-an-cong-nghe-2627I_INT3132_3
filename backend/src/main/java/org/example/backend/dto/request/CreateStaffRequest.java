package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo tài khoản nhân viên (Lễ tân hoặc Admin)")
public class CreateStaffRequest {

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Schema(description = "Email đăng nhập của nhân viên", example = "staff.reception@hospital.com")
    private String email;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^\\+[0-9]{8,15}$", message = "Số điện thoại phải có định dạng quốc tế, ví dụ +84912345678")
    @Schema(description = "Số điện thoại liên hệ", example = "+84912345678")
    private String phone;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 50, message = "Mật khẩu phải từ 6 đến 50 ký tự")
    @Schema(description = "Mật khẩu khởi tạo", example = "Password@123")
    private String password;

    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    @Schema(description = "Họ và tên nhân viên", example = "Trần Thị B")
    private String fullName;

    @NotNull(message = "Vai trò (role) không được để trống")
    @Schema(description = "Vai trò tài khoản (RECEPTIONIST hoặc ADMIN)", example = "RECEPTIONIST")
    private Role role;

    @Builder.Default
    @Schema(description = "Trạng thái tài khoản (mặc định ACTIVE)", example = "ACTIVE")
    private AccountStatus status = AccountStatus.ACTIVE;
}

