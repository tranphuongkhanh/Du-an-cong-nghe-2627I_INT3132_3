package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AppointmentResponse;
import org.example.backend.service.ReceptionQueueService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('RECEPTIONIST')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Check-in và hàng chờ", description = "Lễ tân check-in bệnh nhân, xem hàng chờ và ghi nhận vắng mặt")
public class ReceptionQueueController {
    private final ReceptionQueueService service;

    @PostMapping("/reception/appointments/{id}/check-in")
    @Operation(summary = "Check-in bệnh nhân", description = "Cấp số thứ tự theo bác sĩ và ngày khám.")
    public ResponseEntity<ApiResponse<AppointmentResponse>> checkIn(@PathVariable Long id) {
        AppointmentResponse appointment = service.checkIn(id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Check-in thành công", appointment);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/reception/queue")
    @Operation(summary = "Xem hàng chờ trong ngày")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> queue(
            @RequestParam Long doctorId,
            @RequestParam LocalDate date) {
        List<AppointmentResponse> queue = service.queue(doctorId, date);
        ApiResponse<List<AppointmentResponse>> response = ApiResponse.success(queue);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/appointments/{id}/no-show")
    @Operation(summary = "Đánh dấu bệnh nhân vắng mặt")
    public ResponseEntity<ApiResponse<AppointmentResponse>> noShow(@PathVariable Long id) {
        AppointmentResponse appointment = service.noShow(id);
        ApiResponse<AppointmentResponse> response = ApiResponse.success("Đã đánh dấu bệnh nhân vắng mặt", appointment);
        return ResponseEntity.ok(response);
    }
}
