package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.UpdateWorkScheduleRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.WorkScheduleResponse;
import org.example.backend.service.DoctorScheduleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/schedules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý lịch làm việc (Admin)", description = "Điều chỉnh ca làm việc của bác sĩ")
public class AdminScheduleController {
    private final DoctorScheduleService scheduleService;

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật ca làm việc của bác sĩ",
            description = "Cập nhật ngày, giờ và thời lượng slot; tự sinh lại slot. Không cho sửa ngày nghỉ hoặc ca đã có lịch hẹn.")
    public ResponseEntity<ApiResponse<WorkScheduleResponse>> update(
            @Parameter(description = "ID ca làm việc", example = "1") @PathVariable Long id,
            @Valid @RequestBody UpdateWorkScheduleRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật ca làm việc thành công", scheduleService.adminUpdate(id, request)));
    }
}
