package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AuditLogResponse;
import org.example.backend.enums.AuditAction;
import org.example.backend.exception.BadRequestException;
import org.example.backend.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminAuditLogService {
    private static final int MAX_PAGE_SIZE = 100;
    private final AuditLogRepository auditLogs;

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(Long accountId, Long patientProfileId, AuditAction action,
            Instant from, Instant to, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to))
            throw new BadRequestException("Thời điểm from phải trước hoặc bằng to");
        Pageable bounded = PageRequest.of(Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE));
        return auditLogs.search(accountId, patientProfileId, action, from, to, bounded).map(AuditLogResponse::fromEntity);
    }
}
