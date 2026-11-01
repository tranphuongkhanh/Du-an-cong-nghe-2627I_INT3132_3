package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.SpecialtyResponse;
import org.example.backend.service.SpecialtyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/specialties")
@RequiredArgsConstructor
@Tag(name = "Chuyên khoa (Public)", description = "Các API tra cứu thông tin chuyên khoa công khai dành cho khách và người dùng")
public class SpecialtyController {

    private final SpecialtyService specialtyService;

    @GetMapping
    @Operation(
            summary = "Lấy danh sách chuyên khoa đang hoạt động",
            description = "Trả về danh sách tất cả các chuyên khoa có trạng thái active = true. Có thể tìm kiếm theo từ khóa tên hoặc mô tả."
    )
    public ResponseEntity<ApiResponse<List<SpecialtyResponse>>> getActiveSpecialties(
            @Parameter(description = "Từ khóa tìm kiếm theo tên hoặc mô tả chuyên khoa")
            @RequestParam(name = "q", required = false) String q) {
        List<SpecialtyResponse> response = specialtyService.getActiveSpecialties(q);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Xem chi tiết chuyên khoa đang hoạt động",
            description = "Trả về thông tin chi tiết của một chuyên khoa đang hoạt động theo ID. Trả về 404 nếu không tìm thấy hoặc chuyên khoa đang bị ẩn."
    )
    public ResponseEntity<ApiResponse<SpecialtyResponse>> getActiveSpecialtyById(
            @Parameter(description = "ID của chuyên khoa", example = "1")
            @PathVariable Long id) {
        SpecialtyResponse response = specialtyService.getActiveSpecialtyById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}

