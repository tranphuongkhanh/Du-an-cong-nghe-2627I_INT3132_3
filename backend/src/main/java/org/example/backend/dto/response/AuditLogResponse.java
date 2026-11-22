package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.AuditLog;
import org.example.backend.enums.AuditAction;
import java.time.Instant;

@Getter @Builder
public class AuditLogResponse {
    private Long id;
    private Long accountId;
    private AuditAction action;
    private String entity;
    private Long entityId;
    private Long patientProfileId;
    private String ipAddress;
    private String detail;
    private Instant createdAt;

    public static AuditLogResponse fromEntity(AuditLog log) {
        return AuditLogResponse.builder().id(log.getId()).accountId(log.getAccountId()).action(log.getAction())
                .entity(log.getEntity()).entityId(log.getEntityId()).patientProfileId(log.getPatientProfileId())
                .ipAddress(log.getIpAddress()).detail(log.getDetail()).createdAt(log.getCreatedAt()).build();
    }
}
