package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyRequest;
import org.example.backend.dto.request.UpdateSpecialtyStatusRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.SpecialtyResponse;
import org.example.backend.service.SpecialtyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/specialties")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý Chuyên khoa (Admin)", description = "Các API thêm, sửa, xem và bật/tắt trạng thái hoạt động của chuyên khoa dành cho Admin")
public class AdminSpecialtyController {

    private final SpecialtyService specialtyService;

    @GetMapping
    @Operation(
            summary = "Danh sách toàn bộ chuyên khoa (Admin)",
            description = "Lấy danh sách tất cả các chuyên khoa trong hệ thống (cả active và inactive). Hỗ trợ tìm kiếm theo từ khóa và lọc theo trạng thái active."
    )
    public ResponseEntity<ApiResponse<List<SpecialtyResponse>>> getAllSpecialties(
            @Parameter(description = "Từ khóa tìm kiếm theo tên hoặc mô tả")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Lọc theo trạng thái active (true/false)")
            @RequestParam(required = false) Boolean active) {
        List<SpecialtyResponse> response = specialtyService.getAllSpecialties(keyword, active);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Xem chi tiết chuyên khoa (Admin)",
            description = "Lấy thông tin chi tiết của một chuyên khoa theo ID (kể cả chuyên khoa đang bị ẩn)."
    )
    public ResponseEntity<ApiResponse<SpecialtyResponse>> getSpecialtyById(
            @Parameter(description = "ID của chuyên khoa", example = "1")
            @PathVariable Long id) {
        SpecialtyResponse response = specialtyService.getSpecialtyById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(
            summary = "Thêm mới chuyên khoa",
            description = "Tạo một chuyên khoa mới trong hệ thống. Tên chuyên khoa không được trùng lặp."
    )
    public ResponseEntity<ApiResponse<SpecialtyResponse>> createSpecialty(
            @Valid @RequestBody CreateSpecialtyRequest request) {
        SpecialtyResponse response = specialtyService.createSpecialty(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm chuyên khoa thành công", response));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Cập nhật toàn bộ thông tin chuyên khoa",
            description = "Cập nhật tên, mô tả và trạng thái hoạt động của chuyên khoa. Tên chuyên khoa không được trùng lặp với chuyên khoa khác."
    )
    public ResponseEntity<ApiResponse<SpecialtyResponse>> updateSpecialty(
            @Parameter(description = "ID của chuyên khoa cần cập nhật", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpecialtyRequest request) {
        SpecialtyResponse response = specialtyService.updateSpecialty(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật chuyên khoa thành công", response));
    }

    @PatchMapping("/{id}")
    @Operation(
            summary = "Bật hoặc tắt trạng thái active của chuyên khoa",
            description = "Thay đổi trạng thái hoạt động (bật/tắt) của chuyên khoa mà không cần truyền lại toàn bộ thông tin."
    )
    public ResponseEntity<ApiResponse<SpecialtyResponse>> updateSpecialtyStatus(
            @Parameter(description = "ID của chuyên khoa cần bật/tắt", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpecialtyStatusRequest request) {
        SpecialtyResponse response = specialtyService.updateSpecialtyStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái chuyên khoa thành công", response));
    }
}

