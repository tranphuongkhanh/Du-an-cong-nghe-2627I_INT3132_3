package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu thay đổi trạng thái hoạt động của chuyên khoa")
public class UpdateSpecialtyStatusRequest {

    @NotNull(message = "Trạng thái active không được để trống")
    @Schema(description = "Trạng thái kích hoạt (true: kích hoạt, false: tạm dừng)", example = "true")
    private Boolean active;
}

