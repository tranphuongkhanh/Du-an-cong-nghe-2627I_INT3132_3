package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.DoctorResponse;
import org.example.backend.dto.response.PublicWorkScheduleResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.dto.response.TimeSlotResponse;
import org.example.backend.service.DoctorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/doctors")
@RequiredArgsConstructor
@Tag(name = "Tra cứu Bác sĩ (Public)", description = "Các API công khai tìm kiếm bác sĩ, xem chi tiết hồ sơ nghề nghiệp, slot khám trống và đánh giá")
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping
    @Operation(
            summary = "Tìm kiếm bác sĩ (có phân trang)",
            description = "Tìm bác sĩ theo specialtyId, q (tên), có phân trang; kèm ratingAvg, ratingCount. Chỉ trả về bác sĩ đang hoạt động (active = true)."
    )
    public ResponseEntity<ApiResponse<Page<DoctorResponse>>> searchDoctors(
            @Parameter(description = "Lọc theo ID chuyên khoa")
            @RequestParam(required = false) Long specialtyId,
            @Parameter(description = "Từ khóa tìm kiếm theo họ tên bác sĩ")
            @RequestParam(required = false) String q,
            @PageableDefault(size = 10, sort = "ratingAvg", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<DoctorResponse> response = doctorService.searchPublicDoctors(specialtyId, q, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Hồ sơ nghề nghiệp của bác sĩ",
            description = "Xem chi tiết hồ sơ nghề nghiệp của một bác sĩ đang hoạt động theo ID."
    )
    public ResponseEntity<ApiResponse<DoctorResponse>> getDoctorProfile(
            @Parameter(description = "ID của bác sĩ", example = "1")
            @PathVariable Long id) {
        DoctorResponse response = doctorService.getPublicDoctorById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/schedules")
    @Operation(summary = "Tra cứu ca làm việc và ngày nghỉ của bác sĩ",
            description = "Khoảng ngày bao gồm hai đầu mút, tối đa 31 ngày. Tham số from, to có định dạng dd-MM-yyyy. Mặc định từ hôm nay đến 14 ngày sau.")
    public ResponseEntity<ApiResponse<List<PublicWorkScheduleResponse>>> getDoctorSchedules(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(doctorService.getPublicDoctorSchedules(id, from, to)));
    }

    @GetMapping("/{id}/slots")
    @Operation(
            summary = "Tra cứu slot khám trống của bác sĩ",
            description = "Slot trống theo from, to (mặc định 14 ngày tới nếu không truyền). Chỉ trả slot AVAILABLE và chưa qua giờ."
    )
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getDoctorAvailableSlots(
            @Parameter(description = "ID của bác sĩ", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Ngày bắt đầu (định dạng dd-MM-yyyy, mặc định là ngày hôm nay)", example = "08-11-2026")
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate from,
            @Parameter(description = "Ngày kết thúc (định dạng dd-MM-yyyy, mặc định 14 ngày sau ngày bắt đầu)", example = "22-11-2026")
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate to) {
        List<TimeSlotResponse> response = doctorService.getAvailableDoctorSlots(id, from, to);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/reviews")
    @Operation(
            summary = "Xem đánh giá của bệnh nhân về bác sĩ",
            description = "Lấy danh sách đánh giá của bệnh nhân dành cho bác sĩ, có phân trang sắp xếp mới nhất."
    )
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getDoctorReviews(
            @Parameter(description = "ID của bác sĩ", example = "1")
            @PathVariable Long id,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<ReviewResponse> response = doctorService.getDoctorReviews(id, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
