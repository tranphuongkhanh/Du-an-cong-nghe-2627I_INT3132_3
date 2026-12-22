package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateReceptionPatientRequest;
import org.example.backend.dto.request.UpdateReceptionPatientRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.ReceptionPatientResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.ReceptionPatientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('RECEPTIONIST')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Hồ sơ hành chính bệnh nhân", description = "Lễ tân tra cứu, tạo hồ sơ vãng lai và cập nhật thông tin hành chính")
public class ReceptionPatientController {
    private final ReceptionPatientService service;

    @GetMapping("/reception/patients")
    @Operation(summary = "Tìm kiếm hồ sơ bệnh nhân", description = "Tìm theo tên, số điện thoại hoặc mã hồ sơ; q có thể bỏ trống để lấy danh sách.")
    public ResponseEntity<ApiResponse<List<ReceptionPatientResponse>>> search(@RequestParam(required = false) String q) {
        List<ReceptionPatientResponse> patients = service.search(q);
        ApiResponse<List<ReceptionPatientResponse>> response = ApiResponse.success(patients);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reception/patients")
    @Operation(summary = "Tạo hồ sơ bệnh nhân vãng lai")
    public ResponseEntity<ApiResponse<ReceptionPatientResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateReceptionPatientRequest request) {
        ReceptionPatientResponse patient = service.create(principal.getId(), request);
        ApiResponse<ReceptionPatientResponse> response = ApiResponse.success("Tạo hồ sơ thành công", patient);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/reception/patients/{id}")
    @Operation(summary = "Chi tiết hồ sơ bệnh nhân")
    public ResponseEntity<ApiResponse<ReceptionPatientResponse>> get(@PathVariable Long id) {
        ReceptionPatientResponse patient = service.get(id);
        ApiResponse<ReceptionPatientResponse> response = ApiResponse.success(patient);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/reception/patients/{id}")
    @Operation(summary = "Cập nhật thông tin hành chính bệnh nhân")
    public ResponseEntity<ApiResponse<ReceptionPatientResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateReceptionPatientRequest request) {
        ReceptionPatientResponse patient = service.update(id, request);
        ApiResponse<ReceptionPatientResponse> response = ApiResponse.success("Cập nhật hồ sơ thành công", patient);
        return ResponseEntity.ok(response);
    }
}
