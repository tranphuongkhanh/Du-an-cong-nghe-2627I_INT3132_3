package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.UpdateSystemConfigRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.SystemConfigResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AdminSystemConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/admin/config")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Cấu hình hệ thống (Admin)", description = "Xem và cập nhật cấu hình lịch hẹn, nhắc lịch và chính sách hoàn tiền")
public class AdminSystemConfigController {
    private final AdminSystemConfigService service;

    @GetMapping
    @Operation(summary = "Danh sách cấu hình hệ thống", description = "Trả cấu hình được phép quản lý qua API cùng mô tả và thông tin cập nhật gần nhất.")
    public ResponseEntity<ApiResponse<List<SystemConfigResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list()));
    }

    @PutMapping("/{key}")
    @Operation(summary = "Cập nhật cấu hình hệ thống", description = "Cập nhật giá trị một cấu hình cho phép. Body gồm configValue; giá trị được kiểm tra theo loại cấu hình.")
    public ResponseEntity<ApiResponse<SystemConfigResponse>> update(
            @Parameter(description = "Khóa cấu hình", example = "cancel_deadline_hours") @PathVariable String key,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateSystemConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật cấu hình thành công", service.update(principal.getId(), key, request)));
    }
}
