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
@Schema(description = "Yêu cầu tạo mới chuyên khoa")
public class CreateSpecialtyRequest {

    @NotBlank(message = "Tên chuyên khoa không được để trống")
    @Size(max = 100, message = "Tên chuyên khoa tối đa 100 ký tự")
    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi")
    private String name;

    @Schema(description = "Mô tả chi tiết chuyên khoa", example = "Khám và điều trị các bệnh lý ở trẻ em")
    private String description;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động (mặc định là true)", example = "true")
    private Boolean active = true;
}

