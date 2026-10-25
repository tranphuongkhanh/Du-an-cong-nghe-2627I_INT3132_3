package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.UpdateProfileRequest;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
@Tag(name = "Tài khoản cá nhân (/me)", description = "Các API xem và cập nhật hồ sơ cá nhân của người dùng đang đăng nhập")
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    @Operation(summary = "Xem thông tin tài khoản hiện tại", description = "Trả về thông tin chi tiết tài khoản và role của người dùng đang đăng nhập.")
    public ResponseEntity<ApiResponse<AccountResponse>> getMe(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        AccountResponse response = accountService.getMe(userPrincipal.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping
    @Operation(summary = "Cập nhật thông tin cá nhân", description = "Cập nhật fullName, email, hoặc phone. Nếu đổi email sẽ yêu cầu xác thực lại email mới.")
    public ResponseEntity<ApiResponse<AccountResponse>> updateMe(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                                 @Valid @RequestBody UpdateProfileRequest request) {
        AccountResponse response = accountService.updateMe(userPrincipal.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thông tin thành công", response));
    }
}
