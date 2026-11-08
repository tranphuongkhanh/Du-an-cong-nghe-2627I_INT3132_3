package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreatePatientProfileRequest;
import org.example.backend.dto.request.UpdatePatientProfileRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.PatientProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/me/profiles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Hồ sơ người thân", description = "Các API quản lý hồ sơ bản thân và người thân của bệnh nhân")
public class PatientProfileController {

    private final PatientProfileService patientProfileService;

    @GetMapping
    @Operation(
            summary = "Danh sách hồ sơ dưới tài khoản",
            description = "Lấy danh sách tất cả hồ sơ bệnh nhân dưới tài khoản hiện tại (bao gồm bản thân và người thân)"
    )
    public ResponseEntity<ApiResponse<List<PatientProfileResponse>>> getMyProfiles(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        List<PatientProfileResponse> response = patientProfileService.getMyProfiles(userPrincipal.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(
            summary = "Thêm hồ sơ người thân",
            description = "Thêm hồ sơ người thân mới (relationship: CHILD, PARENT, SPOUSE, OTHER...)"
    )
    public ResponseEntity<ApiResponse<PatientProfileResponse>> createProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Valid @RequestBody CreatePatientProfileRequest request) {
        PatientProfileResponse response = patientProfileService.createProfile(userPrincipal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm hồ sơ người thân thành công", response));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Chi tiết một hồ sơ của mình",
            description = "Lấy thông tin chi tiết của một hồ sơ y tế thuộc quyền quản lý của tài khoản hiện tại"
    )
    public ResponseEntity<ApiResponse<PatientProfileResponse>> getMyProfileById(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Parameter(description = "ID của hồ sơ bệnh nhân", example = "1")
            @PathVariable Long id) {
        PatientProfileResponse response = patientProfileService.getMyProfileById(userPrincipal.getId(), id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Cập nhật hồ sơ",
            description = "Cập nhật thông tin chi tiết một hồ sơ bệnh nhân của tài khoản"
    )
    public ResponseEntity<ApiResponse<PatientProfileResponse>> updateProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Parameter(description = "ID của hồ sơ bệnh nhân cần cập nhật", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdatePatientProfileRequest request) {
        PatientProfileResponse response = patientProfileService.updateProfile(userPrincipal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật hồ sơ thành công", response));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Xóa hồ sơ người thân",
            description = "Chỉ xóa được hồ sơ chưa có lịch hẹn hoặc bệnh án (409 nếu đã có); không xóa hồ sơ SELF"
    )
    public ResponseEntity<ApiResponse<Void>> deleteProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Parameter(description = "ID của hồ sơ bệnh nhân cần xóa", example = "1")
            @PathVariable Long id) {
        patientProfileService.deleteProfile(userPrincipal.getId(), id);
        return ResponseEntity.ok(ApiResponse.message("Xóa hồ sơ thành công"));
    }
}

