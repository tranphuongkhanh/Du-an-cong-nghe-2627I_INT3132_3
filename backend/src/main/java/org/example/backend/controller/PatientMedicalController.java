package org.example.backend.controller;

import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.PatientMedicalService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Hồ sơ y tế bệnh nhân", description = "Tra cứu bệnh án, tải đơn thuốc và tệp đính kèm từ hồ sơ y tế")
public class PatientMedicalController {
    private final PatientMedicalService service;

    @GetMapping("/me/medical-records")
    @Operation(summary = "Danh sách hồ sơ y tế của tôi", description = "Lọc theo profileId nếu chỉ muốn xem hồ sơ của một bệnh nhân trong tài khoản.")
    public ResponseEntity<ApiResponse<List<MedicalRecordResponse>>> list(@AuthenticationPrincipal UserPrincipal p, @RequestParam(required = false) Long profileId) {
        return ResponseEntity.ok(ApiResponse.success(service.list(p.getId(), profileId)));
    }
    @GetMapping("/medical-records/{id}")
    @Operation(summary = "Chi tiết hồ sơ y tế", description = "Trả chẩn đoán, đơn thuốc và metadata tệp đính kèm; chỉ truy cập hồ sơ thuộc tài khoản hiện tại.")
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> get(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.get(p.getId(), id)));
    }
    @GetMapping("/attachments/{id}/download")
    @Operation(summary = "Tải tệp đính kèm", description = "Tải tệp xét nghiệm hoặc hình ảnh từ MinIO sau khi xác thực quyền sở hữu hồ sơ.")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        var file = service.downloadAttachment(p.getId(), id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(file.fileName(), java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20")).body(file.data());
    }
    @GetMapping("/medical-records/{id}/prescription")
    @Operation(summary = "Tải đơn thuốc PDF", description = "Tạo và tải bản PDF đơn thuốc của hồ sơ y tế thuộc tài khoản hiện tại.")
    public ResponseEntity<byte[]> prescription(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=prescription-" + id + ".pdf").body(service.prescriptionPdf(p.getId(), id));
    }
}
