package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.example.backend.enums.AccountStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu thay đổi trạng thái tài khoản")
public class UpdateAccountStatusRequest {

    @NotNull(message = "Trạng thái tài khoản không được để trống")
    @Schema(description = "Trạng thái mới của tài khoản (ACTIVE, LOCKED)", example = "LOCKED")
    private AccountStatus status;
}

