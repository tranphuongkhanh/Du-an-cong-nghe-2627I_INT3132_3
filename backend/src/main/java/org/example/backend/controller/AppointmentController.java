package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CancelAppointmentRequest;
import org.example.backend.dto.request.CreateAppointmentRequest;
import org.example.backend.dto.request.RescheduleAppointmentRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Đặt lịch khám", description = "Đặt, tra cứu, hủy và đổi lịch khám của bệnh nhân")
public class AppointmentController {
    private final AppointmentService appointmentService;

    @PostMapping("/appointments")
    @Operation(summary = "Đặt lịch khám")
    public ResponseEntity<ApiResponse<AppointmentResponse>> create(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Đặt lịch thành công",
                appointmentService.create(principal.getId(), request)));
    }

    @GetMapping("/me/appointments")
    @Operation(summary = "Danh sách lịch hẹn của tôi")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> list(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) AppointmentStatus status, @RequestParam(required = false) Long profileId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.listMine(principal.getId(), status, profileId, from, to)));
    }

    @GetMapping("/appointments/{id}")
    @Operation(summary = "Chi tiết lịch hẹn")
    public ResponseEntity<ApiResponse<AppointmentResponse>> get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.getMine(principal.getId(), id)));
    }

    @PostMapping("/appointments/{id}/cancel")
    @Operation(summary = "Hủy lịch hẹn")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id, @Valid @RequestBody(required = false) CancelAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Hủy lịch thành công", appointmentService.cancel(principal.getId(), id,
                request == null ? new CancelAppointmentRequest() : request)));
    }

    @PostMapping("/appointments/{id}/reschedule")
    @Operation(summary = "Đổi lịch hẹn")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reschedule(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id, @Valid @RequestBody RescheduleAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Đổi lịch thành công", appointmentService.reschedule(principal.getId(), id, request)));
    }
}
