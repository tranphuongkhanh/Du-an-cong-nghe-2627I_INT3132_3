package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.ServiceResponse;
import org.example.backend.service.MedicalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/services")
@RequiredArgsConstructor
@Tag(name = "Dịch vụ khám (Public)", description = "Các API tra cứu bảng giá và thông tin dịch vụ khám dành cho khách và người dùng")
public class ServiceController {

    private final MedicalService medicalService;

    @GetMapping
    @Operation(
            summary = "Lấy danh sách bảng giá dịch vụ khám đang hoạt động",
            description = "Trả về danh sách các dịch vụ khám đang active = true. Có thể lọc theo chuyên khoa (specialtyId) hoặc tìm kiếm theo từ khóa (q)."
    )
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> getActiveServices(
            @Parameter(description = "ID của chuyên khoa để lọc bảng giá", example = "1")
            @RequestParam(required = false) Long specialtyId,
            @Parameter(description = "Từ khóa tìm kiếm theo tên hoặc mô tả dịch vụ")
            @RequestParam(name = "q", required = false) String q) {
        List<ServiceResponse> response = medicalService.getActiveServices(specialtyId, q);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Xem chi tiết dịch vụ khám đang hoạt động",
            description = "Trả về thông tin chi tiết của một dịch vụ khám đang hoạt động theo ID."
    )
    public ResponseEntity<ApiResponse<ServiceResponse>> getActiveServiceById(
            @Parameter(description = "ID của dịch vụ", example = "1")
            @PathVariable Long id) {
        ServiceResponse response = medicalService.getActiveServiceById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}

