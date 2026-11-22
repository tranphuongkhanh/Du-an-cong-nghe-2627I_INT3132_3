package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.service.AdminAppointmentService;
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
@RequestMapping("/admin/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý lịch hẹn (Admin)", description = "Tra cứu toàn bộ lịch hẹn và lọc theo bác sĩ, chuyên khoa, trạng thái, khoảng thời gian")
public class AdminAppointmentController {
    private final AdminAppointmentService service;

    @GetMapping
    @Operation(summary = "Danh sách lịch hẹn toàn hệ thống",
            description = "Lọc theo doctorId, specialtyId, status, from và to. Kết quả phân trang, sắp xếp theo giờ khám mới nhất trước; tối đa 100 kết quả mỗi trang.")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> search(
            @Parameter(description = "ID bác sĩ") @RequestParam(required = false) Long doctorId,
            @Parameter(description = "ID chuyên khoa") @RequestParam(required = false) Long specialtyId,
            @Parameter(description = "Trạng thái lịch hẹn") @RequestParam(required = false) AppointmentStatus status,
            @Parameter(description = "Thời điểm bắt đầu, ISO-8601", example = "2026-11-01T00:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Thời điểm kết thúc, ISO-8601", example = "2026-11-30T23:59:59Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.search(doctorId, specialtyId, status, from, to, pageable)));
    }
}
