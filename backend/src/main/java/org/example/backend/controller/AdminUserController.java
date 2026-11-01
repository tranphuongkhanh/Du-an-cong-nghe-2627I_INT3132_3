package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AdminUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Quản lý Người dùng & Nhân viên (Admin)", description = "Các API tạo tài khoản nhân viên (lễ tân, admin), tạo tài khoản người dùng, đổi role, reset mật khẩu và khóa/mở khóa tài khoản")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @PostMapping("/admin/staff")
    @Operation(
            summary = "Tạo tài khoản nhân viên phòng khám",
            description = "Tạo tài khoản với vai trò RECEPTIONIST (Lễ tân) hoặc ADMIN. Trạng thái mặc định ACTIVE, emailVerified = true."
    )
    public ResponseEntity<ApiResponse<AccountResponse>> createStaff(
            @Valid @RequestBody CreateStaffRequest request) {
        AccountResponse response = adminUserService.createStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo tài khoản nhân viên thành công", response));
    }

    @GetMapping("/admin/users")
    @Operation(
            summary = "Tìm kiếm và lọc danh sách tài khoản",
            description = "Lấy danh sách tài khoản trong hệ thống. Hỗ trợ lọc theo vai trò (Role), trạng thái tài khoản (Status) và từ khóa (tên, email, số điện thoại)."
    )
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getAllUsers(
            @Parameter(description = "Lọc theo vai trò (PATIENT, DOCTOR, RECEPTIONIST, ADMIN)")
            @RequestParam(required = false) Role role,
            @Parameter(description = "Lọc theo trạng thái tài khoản (ACTIVE, PENDING_VERIFY, LOCKED)")
            @RequestParam(required = false) AccountStatus status,
            @Parameter(description = "Từ khóa tìm kiếm theo họ tên, email hoặc số điện thoại")
            @RequestParam(required = false) String q) {
        List<AccountResponse> response = adminUserService.getAllUsers(role, status, q);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/admin/users/{id}/status")
    @Operation(
            summary = "Khóa hoặc mở khóa tài khoản người dùng",
            description = "Cập nhật trạng thái của tài khoản (ACTIVE, LOCKED). Nếu tài khoản bị khóa (LOCKED), toàn bộ Refresh Token của tài khoản sẽ bị thu hồi ngay lập tức."
    )
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccountStatus(
            @Parameter(description = "ID của tài khoản cần cập nhật trạng thái", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentAdmin,
            @Valid @RequestBody UpdateAccountStatusRequest request) {
        Long currentAdminId = currentAdmin != null ? currentAdmin.getId() : null;
        AccountResponse response = adminUserService.updateAccountStatus(currentAdminId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái tài khoản thành công", response));
    }

    @PostMapping("/admin/users/{id}/reset-password")
    @Operation(
            summary = "Đặt lại mật khẩu cho tài khoản người dùng",
            description = "Admin thiết lập mật khẩu mới cho tài khoản chỉ định. Toàn bộ phiên đăng nhập (Refresh Token) của tài khoản này sẽ bị thu hồi để đảm bảo bảo mật."
    )
    public ResponseEntity<ApiResponse<Void>> resetUserPassword(
            @Parameter(description = "ID của tài khoản cần đặt lại mật khẩu", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentAdmin,
            @Valid @RequestBody AdminResetPasswordRequest request) {
        Long currentAdminId = currentAdmin != null ? currentAdmin.getId() : null;
        adminUserService.resetUserPassword(currentAdminId, id, request);
        return ResponseEntity.ok(ApiResponse.message("Đặt lại mật khẩu cho tài khoản thành công"));
    }

    @PutMapping("/admin/users/{id}/role")
    @Operation(
            summary = "Gán hoặc thu hồi vai trò (role) người dùng",
            description = "Thay đổi vai trò của người dùng (PATIENT, RECEPTIONIST, ADMIN). Toàn bộ phiên đăng nhập cũ sẽ bị thu hồi để buộc đăng nhập lại với quyền mới."
    )
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccountRole(
            @Parameter(description = "ID của tài khoản cần thay đổi role", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentAdmin,
            @Valid @RequestBody UpdateRoleRequest request) {
        Long currentAdminId = currentAdmin != null ? currentAdmin.getId() : null;
        AccountResponse response = adminUserService.updateAccountRole(currentAdminId, id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật vai trò người dùng thành công", response));
    }
}
