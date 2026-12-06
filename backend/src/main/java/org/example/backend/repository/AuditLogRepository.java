package org.example.backend.repository;

import org.example.backend.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.example.backend.enums.AuditAction;
import java.time.Instant;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query(value = """
            SELECT a FROM AuditLog a
            WHERE (:accountId IS NULL OR a.accountId = :accountId)
              AND (:patientProfileId IS NULL OR a.patientProfileId = :patientProfileId)
              AND (:action IS NULL OR a.action = :action)
              AND a.createdAt >= COALESCE(:fromTime, a.createdAt)
              AND a.createdAt <= COALESCE(:toTime, a.createdAt)
            ORDER BY a.createdAt DESC, a.id DESC
            """,
            countQuery = """
            SELECT COUNT(a) FROM AuditLog a
            WHERE (:accountId IS NULL OR a.accountId = :accountId)
              AND (:patientProfileId IS NULL OR a.patientProfileId = :patientProfileId)
              AND (:action IS NULL OR a.action = :action)
              AND a.createdAt >= COALESCE(:fromTime, a.createdAt)
              AND a.createdAt <= COALESCE(:toTime, a.createdAt)
            """)
    Page<AuditLog> search(@Param("accountId") Long accountId,
            @Param("patientProfileId") Long patientProfileId,
            @Param("action") AuditAction action,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable);
}
