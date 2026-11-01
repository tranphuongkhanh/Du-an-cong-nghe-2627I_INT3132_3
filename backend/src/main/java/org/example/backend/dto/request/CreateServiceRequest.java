package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu tạo mới dịch vụ khám")
public class CreateServiceRequest {

    @NotNull(message = "ID chuyên khoa không được để trống")
    @Schema(description = "ID của chuyên khoa", example = "1")
    private Long specialtyId;

    @NotBlank(message = "Tên dịch vụ không được để trống")
    @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự")
    @Schema(description = "Tên dịch vụ khám", example = "Khám Nhi tổng quát")
    private String name;

    @Schema(description = "Mô tả dịch vụ", example = "Khám lâm sàng tổng quát và đánh giá thể chất cho trẻ")
    private String description;

    @NotNull(message = "Giá dịch vụ không được để trống")
    @DecimalMin(value = "0.0", message = "Giá dịch vụ phải lớn hơn hoặc bằng 0")
    @Schema(description = "Giá dịch vụ (VND)", example = "200000")
    private BigDecimal price;

    @Builder.Default
    @Schema(description = "Trạng thái hoạt động (mặc định là true)", example = "true")
    private Boolean active = true;
}

