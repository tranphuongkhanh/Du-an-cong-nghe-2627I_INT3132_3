package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AdminDashboardResponse;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.service.AdminDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;

@RestController
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Dashboard (Admin)", description = "Tổng hợp lịch hẹn, tỷ lệ hủy/vắng, phân bổ chuyên khoa và doanh thu")
public class AdminDashboardController {
    private final AdminDashboardService service;

    @GetMapping
    @Operation(summary = "Lấy dữ liệu dashboard tổng hợp",
            description = "Gộp số liệu tổng quan, theo trạng thái, theo chuyên khoa và doanh thu/hoàn tiền trong cùng khoảng ngày. Mặc định từ đầu tháng đến hôm nay theo múi giờ Asia/Ho_Chi_Minh.")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> get(
            @Parameter(description = "Ngày bắt đầu, inclusive (yyyy-MM-dd)", example = "2026-11-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Ngày kết thúc, inclusive (yyyy-MM-dd)", example = "2026-11-30")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(service.get(from, to)));
    }
}
