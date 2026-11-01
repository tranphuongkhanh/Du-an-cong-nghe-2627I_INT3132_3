package org.example.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.example.backend.entity.Specialty;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Thông tin chi tiết chuyên khoa")
public class SpecialtyResponse {

    @Schema(description = "ID chuyên khoa", example = "1")
    private Long id;

    @Schema(description = "Tên chuyên khoa", example = "Khoa Nhi")
    private String name;

    @Schema(description = "Mô tả chi tiết chuyên khoa", example = "Khám và điều trị các bệnh lý ở trẻ em")
    private String description;

    @Schema(description = "Trạng thái hoạt động", example = "true")
    private Boolean active;

    @Schema(description = "Thời điểm tạo", example = "2026-11-01T15:30:00Z")
    private Instant createdAt;

    public static SpecialtyResponse fromEntity(Specialty specialty) {
        if (specialty == null) {
            return null;
        }
        return SpecialtyResponse.builder()
                .id(specialty.getId())
                .name(specialty.getName())
                .description(specialty.getDescription())
                .active(specialty.getActive())
                .createdAt(specialty.getCreatedAt())
                .build();
    }
}

