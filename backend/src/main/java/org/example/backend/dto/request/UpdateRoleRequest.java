package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.example.backend.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu thay đổi vai trò (role) người dùng")
public class UpdateRoleRequest {

    @NotNull(message = "Vai trò không được để trống")
    @Schema(description = "Vai trò mới của người dùng (PATIENT, DOCTOR, RECEPTIONIST, ADMIN)", example = "RECEPTIONIST")
    private Role role;
}

