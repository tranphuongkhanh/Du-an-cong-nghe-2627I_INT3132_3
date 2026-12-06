package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.AuthResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Xác thực (Authentication)", description = "Các API đăng ký, đăng nhập, xác thực email, refresh token, đổi mật khẩu")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Đăng ký tài khoản bệnh nhân", description = "Tạo và kích hoạt tài khoản PATIENT ngay, đồng thời tạo hồ sơ SELF mặc định.")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.message("Đăng ký thành công. Vui lòng kiểm tra email để kích hoạt tài khoản."));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Xác thực email bằng token", description = "Kích hoạt tài khoản khi người dùng bấm vào liên kết trong email.")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        authService.verifyEmail(request);
        return ResponseEntity.ok(ApiResponse.message("Xác thực email thành công. Tài khoản của bạn đã được kích hoạt."));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Gửi lại email xác thực", description = "Tạo token xác minh mới và gửi lại vào email người dùng.")
    public ResponseEntity<ApiResponse<Void>> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        authService.resendVerification(request);
        return ResponseEntity.ok(ApiResponse.message("Nếu email tồn tại và chưa được kích hoạt, liên kết mới đã được gửi."));
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập", description = "Đăng nhập bằng email/số điện thoại và mật khẩu. Trả access token, gán refresh token vào HttpOnly Cookie.")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                           HttpServletRequest httpRequest,
                                                           HttpServletResponse httpResponse) {
        AuthResponse response = authService.login(request, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("Đăng nhập thành công", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Làm mới Access Token (Token Rotation)", description = "Đọc Refresh Token từ Cookie, xoay vòng token mới và cấp Access Token mới.")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@CookieValue(name = "refreshToken", required = false) String rawRefreshToken,
                                                             HttpServletRequest httpRequest,
                                                             HttpServletResponse httpResponse) {
        AuthResponse response = authService.refresh(rawRefreshToken, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("Làm mới token thành công", response));
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất phiên hiện tại", description = "Thu hồi Refresh Token của phiên hiện tại và xóa Cookie.")
    public ResponseEntity<ApiResponse<Void>> logout(@CookieValue(name = "refreshToken", required = false) String rawRefreshToken,
                                                    HttpServletResponse httpResponse) {
        authService.logout(rawRefreshToken, httpResponse);
        return ResponseEntity.ok(ApiResponse.message("Đăng xuất thành công"));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Đăng xuất khỏi tất cả thiết bị", description = "Thu hồi toàn bộ Refresh Token của tài khoản hiện tại trên mọi thiết bị.")
    public ResponseEntity<ApiResponse<Void>> logoutAll(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                       HttpServletResponse httpResponse) {
        authService.logoutAll(userPrincipal.getId(), httpResponse);
        return ResponseEntity.ok(ApiResponse.message("Đã thu hồi tất cả các phiên đăng nhập thành công"));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Yêu cầu đặt lại mật khẩu", description = "Gửi email chứa liên kết đặt lại mật khẩu. Luôn trả về 202 để chống dò quét email.")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.message("Nếu email tồn tại trong hệ thống, hướng dẫn đặt lại mật khẩu đã được gửi."));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu bằng token", description = "Kiểm tra token reset và cập nhật mật khẩu mới, đồng thời hủy mọi phiên đăng nhập cũ.")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.message("Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại."));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Đổi mật khẩu khi đang đăng nhập", description = "Cần cung cấp mật khẩu cũ và mật khẩu mới.")
    public ResponseEntity<ApiResponse<Void>> changePassword(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userPrincipal.getId(), request);
        return ResponseEntity.ok(ApiResponse.message("Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới."));
    }
}
