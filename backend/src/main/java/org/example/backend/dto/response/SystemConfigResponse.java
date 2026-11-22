package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.SystemConfig;
import java.time.Instant;

@Getter @Builder
public class SystemConfigResponse {
    private String configKey;
    private String configValue;
    private String description;
    private Long updatedBy;
    private Instant updatedAt;

    public static SystemConfigResponse fromEntity(SystemConfig config) {
        return SystemConfigResponse.builder().configKey(config.getConfigKey()).configValue(config.getConfigValue())
                .description(config.getDescription())
                .updatedBy(config.getUpdatedBy() == null ? null : config.getUpdatedBy().getId())
                .updatedAt(config.getUpdatedAt()).build();
    }
}
