package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AuditLogResponse;
import org.example.backend.enums.AuditAction;
import org.example.backend.service.AdminAuditLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.Instant;

@RestController
@RequestMapping("/admin/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Audit log (Admin)", description = "Tra cứu lịch sử truy cập và thao tác trên hồ sơ bệnh nhân")
public class AdminAuditLogController {
    private final AdminAuditLogService service;

    @GetMapping
    @Operation(summary = "Tra cứu audit log", description = "Lọc theo accountId, patientProfileId, action và khoảng thời gian; phân trang mới nhất trước, tối đa 100 bản ghi mỗi trang.")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> search(
            @Parameter(description = "ID tài khoản thực hiện hành động") @RequestParam(required = false) Long accountId,
            @Parameter(description = "ID hồ sơ bệnh nhân được truy cập") @RequestParam(required = false) Long patientProfileId,
            @Parameter(description = "Loại hành động") @RequestParam(required = false) AuditAction action,
            @Parameter(description = "Thời điểm bắt đầu, ISO-8601", example = "2026-11-01T00:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Thời điểm kết thúc, ISO-8601", example = "2026-11-30T23:59:59Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.search(accountId, patientProfileId, action, from, to, pageable)));
    }
}
