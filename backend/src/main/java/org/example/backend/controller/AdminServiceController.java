package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateServiceRequest;
import org.example.backend.dto.request.UpdateServiceRequest;
import org.example.backend.dto.request.UpdateServiceStatusRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.ServiceResponse;
import org.example.backend.service.MedicalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/services")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý Dịch vụ khám (Admin)", description = "Các API thêm, sửa, xem và bật/tắt dịch vụ khám dành cho Admin")
public class AdminServiceController {

    private final MedicalService medicalService;

    @GetMapping
    @Operation(
            summary = "Danh sách toàn bộ dịch vụ khám (Admin)",
            description = "Lấy danh sách tất cả các dịch vụ trong hệ thống (cả active và inactive). Hỗ trợ lọc theo chuyên khoa (specialtyId), keyword và active."
    )
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> getAllServices(
            @Parameter(description = "Lọc theo ID chuyên khoa", example = "1")
            @RequestParam(required = false) Long specialtyId,
            @Parameter(description = "Từ khóa tìm kiếm theo tên hoặc mô tả dịch vụ")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Lọc theo trạng thái active (true/false)")
            @RequestParam(required = false) Boolean active) {
        List<ServiceResponse> response = medicalService.getAllServices(specialtyId, keyword, active);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Xem chi tiết dịch vụ khám (Admin)",
            description = "Lấy thông tin chi tiết một dịch vụ khám theo ID (kể cả dịch vụ đang bị ẩn)."
    )
    public ResponseEntity<ApiResponse<ServiceResponse>> getServiceById(
            @Parameter(description = "ID của dịch vụ", example = "1")
            @PathVariable Long id) {
        ServiceResponse response = medicalService.getServiceById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(
            summary = "Thêm mới dịch vụ khám",
            description = "Tạo một dịch vụ khám mới trong hệ thống gắn với chuyên khoa tương ứng."
    )
    public ResponseEntity<ApiResponse<ServiceResponse>> createService(
            @Valid @RequestBody CreateServiceRequest request) {
        ServiceResponse response = medicalService.createService(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm dịch vụ khám thành công", response));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Cập nhật thông tin dịch vụ khám",
            description = "Cập nhật chuyên khoa, tên, mô tả, giá và trạng thái của dịch vụ."
    )
    public ResponseEntity<ApiResponse<ServiceResponse>> updateService(
            @Parameter(description = "ID của dịch vụ", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateServiceRequest request) {
        ServiceResponse response = medicalService.updateService(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật dịch vụ khám thành công", response));
    }

    @PatchMapping("/{id}")
    @Operation(
            summary = "Bật hoặc tắt trạng thái active của dịch vụ khám",
            description = "Thay đổi trạng thái hoạt động (bật/tắt) của dịch vụ khám mà không cần truyền lại toàn bộ thông tin."
    )
    public ResponseEntity<ApiResponse<ServiceResponse>> updateServiceStatus(
            @Parameter(description = "ID của dịch vụ", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateServiceStatusRequest request) {
        ServiceResponse response = medicalService.updateServiceStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái dịch vụ thành công", response));
    }
}

