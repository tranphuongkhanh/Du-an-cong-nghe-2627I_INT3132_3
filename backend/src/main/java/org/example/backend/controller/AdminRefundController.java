package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.RefundResponse;
import org.example.backend.enums.RefundStatus;
import org.example.backend.service.AdminRefundService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/refunds")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý hoàn tiền (Admin)", description = "Tra cứu, duyệt hoặc từ chối yêu cầu hoàn tiền")
public class AdminRefundController {
    private final AdminRefundService service;

    @GetMapping
    @Operation(summary = "Danh sách yêu cầu hoàn tiền", description = "Xem trạng thái hoàn tự động từ SePay, lọc theo trạng thái và phân trang; mặc định mới nhất trước.")
    public ResponseEntity<ApiResponse<Page<RefundResponse>>> list(
            @Parameter(description = "Lọc theo trạng thái yêu cầu hoàn tiền") @RequestParam(required = false) RefundStatus status,
            @PageableDefault(size = 20, sort = "requestedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.list(status, pageable)));
    }

}
