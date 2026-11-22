package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateDoctorRequest;
import org.example.backend.dto.request.DayOffRequest;
import org.example.backend.dto.request.UpdateDoctorRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.DayOffResponse;
import org.example.backend.service.DoctorService;
import org.example.backend.service.DoctorScheduleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/doctors")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý Bác sĩ (Admin)", description = "Tạo tài khoản, sửa hồ sơ bác sĩ và xử lý ngày nghỉ đột xuất")
public class AdminDoctorController {

    private final DoctorService doctorService;
    private final DoctorScheduleService doctorScheduleService;

    @PostMapping
    @Operation(
            summary = "Tạo tài khoản và hồ sơ bác sĩ",
            description = "Tạo tài khoản bác sĩ cùng hồ sơ bác sĩ trong một transaction."
    )
    public ResponseEntity<ApiResponse<DoctorResponse>> createDoctor(
            @Valid @RequestBody CreateDoctorRequest request) {
        DoctorResponse response = doctorService.createDoctor(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo tài khoản và hồ sơ bác sĩ thành công", response));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Sửa hồ sơ bác sĩ, kích hoạt hoặc ẩn khỏi danh sách",
            description = "Cập nhật thông tin chuyên môn của bác sĩ và trạng thái hoạt động (active)."
    )
    public ResponseEntity<ApiResponse<DoctorResponse>> updateDoctor(
            @Parameter(description = "ID của hồ sơ bác sĩ", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateDoctorRequest request) {
        DoctorResponse response = doctorService.updateDoctor(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật hồ sơ bác sĩ thành công", response));
    }

    @PostMapping("/{id}/day-off")
    @Operation(summary = "Đăng ký ngày nghỉ đột xuất cho bác sĩ",
            description = "Đóng các slot còn trống trong ngày, trả về lịch PENDING/CONFIRMED bị ảnh hưởng và gửi thông báo trong app cho bệnh nhân có tài khoản. Lịch đã check-in hoặc đang khám không bị thay đổi.")
    public ResponseEntity<ApiResponse<DayOffResponse>> dayOff(
            @Parameter(description = "ID hồ sơ bác sĩ", example = "1") @PathVariable Long id,
            @Valid @RequestBody DayOffRequest request) {
        DayOffResponse response = doctorScheduleService.adminDayOff(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đã ghi nhận ngày nghỉ và thông báo các lịch bị ảnh hưởng", response));
    }
}
