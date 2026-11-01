package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu cập nhật thông tin chuyên khoa")
public class UpdateSpecialtyRequest {

    @NotBlank(message = "Tên chuyên khoa không được để trống")
    @Size(max = 100, message = "Tên chuyên khoa tối đa 100 ký tự")
    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi - Sơ sinh")
    private String name;

    @Schema(description = "Mô tả chi tiết chuyên khoa", example = "Khám và điều trị chuyên sâu các bệnh lý ở trẻ em và trẻ sơ sinh")
    private String description;

    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active;
}

