package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.ReceptionCreateAppointmentRequest;
import org.example.backend.dto.request.RescheduleAppointmentRequest;
import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.request.ReassignAppointmentRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.ReceptionAppointmentService;
import org.example.backend.service.ReceptionAffectedAppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('RECEPTIONIST')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý lịch hẹn lễ tân", description = "Lễ tân tra cứu, đặt, xác nhận, hủy và đổi lịch hộ bệnh nhân")
public class ReceptionAppointmentController {
    private final ReceptionAppointmentService service;
    private final ReceptionAffectedAppointmentService affectedAppointmentService;

    @GetMapping("/reception/doctors/{doctorId}/affected-appointments")
    @Operation(summary = "Lịch bị ảnh hưởng do bác sĩ nghỉ", description = "Liệt kê lịch PENDING/CONFIRMED trong ngày nghỉ để lễ tân điều phối.")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> affectedAppointments(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<AppointmentResponse> appointments = affectedAppointmentService.affected(doctorId, date);
        ApiResponse<List<AppointmentResponse>> response = ApiResponse.success(appointments);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/reassign")
    @Operation(summary = "Điều phối lịch sang bác sĩ/khung giờ khác")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reassign(
            @PathVariable Long id,
            @Valid @RequestBody ReassignAppointmentRequest request) {
        AppointmentResponse appointment = affectedAppointmentService.reassign(id, request);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Điều phối lịch thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/reception/appointments")
    @Operation(summary = "Danh sách lịch hẹn", description = "Lọc theo bác sĩ, chuyên khoa, ngày, trạng thái hoặc tên/số điện thoại bệnh nhân.")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> search(
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long specialtyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) String q) {
        List<AppointmentResponse> appointments = service.search(doctorId, specialtyId, date, status, q);
        ApiResponse<List<AppointmentResponse>> response = ApiResponse.success(appointments);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments")
    @Operation(summary = "Đặt lịch hộ bệnh nhân")
    public ResponseEntity<ApiResponse<AppointmentResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReceptionCreateAppointmentRequest request) {
        AppointmentResponse appointment = service.create(principal.getId(), request);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Đặt lịch thành công", appointment);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/reception/appointments/{id}/confirm")
    @Operation(summary = "Xác nhận lịch hẹn PENDING")
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirm(@PathVariable Long id) {
        AppointmentResponse appointment = service.confirm(id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Xác nhận lịch hẹn thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/reject")
    @Operation(summary = "Từ chối lịch hẹn PENDING")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelAppointmentRequest request) {
        String reason = request == null ? "Lịch hẹn bị từ chối bởi lễ tân" : request.getReason();
        AppointmentResponse appointment = service.cancel(principal.getId(), id, reason);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Từ chối lịch hẹn thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/cancel")
    @Operation(summary = "Hủy lịch hộ bệnh nhân")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelAppointmentRequest request) {
        String reason = request == null ? null : request.getReason();
        AppointmentResponse appointment = service.cancel(principal.getId(), id, reason);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Hủy lịch thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/reschedule")
    @Operation(summary = "Đổi lịch hộ bệnh nhân")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleAppointmentRequest request) {
        AppointmentResponse appointment = service.reschedule(id, request.getSlotId());
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Đổi lịch thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/payments/cash")
    @Operation(summary = "Ghi nhận thanh toán tiền mặt", description = "Tạo giao dịch CASH đã thanh toán và xác nhận lịch hẹn.")
    public ResponseEntity<ApiResponse<AppointmentResponse>> receiveCash(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        AppointmentResponse appointment = service.receiveCash(principal.getId(), id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Đã ghi nhận thanh toán tiền mặt", appointment);
        return ResponseEntity.ok(response);
    }
}
