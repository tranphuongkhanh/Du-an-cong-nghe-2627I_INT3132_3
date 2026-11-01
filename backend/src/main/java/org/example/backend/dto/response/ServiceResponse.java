package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin chi tiết dịch vụ khám")
public class ServiceResponse {

    @Schema(description = "ID dịch vụ", example = "1")
    private Long id;

    @Schema(description = "ID chuyên khoa", example = "1")
    private Long specialtyId;

    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi")
    private String specialtyName;

    @Schema(description = "Tên dịch vụ", example = "Khám Nhi tổng quát")
    private String name;

    @Schema(description = "Mô tả chi tiết dịch vụ", example = "Khám lâm sàng tổng quát và đánh giá thể chất cho trẻ")
    private String description;

    @Schema(description = "Giá dịch vụ (VND)", example = "200000")
    private BigDecimal price;

    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active;

    @Schema(description = "Thời điểm tạo", example = "2026-11-01T15:30:00Z")
    private Instant createdAt;

    @Schema(description = "Thời điểm cập nhật gần nhất", example = "2026-11-01T15:30:00Z")
    private Instant updatedAt;

    public static ServiceResponse fromEntity(Service service) {
        if (service == null) {
            return null;
        }
        return ServiceResponse.builder()
                .id(service.getId())
                .specialtyId(service.getSpecialty() != null ? service.getSpecialty().getId() : null)
                .specialtyName(service.getSpecialty() != null ? service.getSpecialty().getName() : null)
                .name(service.getName())
                .description(service.getDescription())
                .price(service.getPrice())
                .active(service.getActive())
                .createdAt(service.getCreatedAt())
                .updatedAt(service.getUpdatedAt())
                .build();
    }
}

