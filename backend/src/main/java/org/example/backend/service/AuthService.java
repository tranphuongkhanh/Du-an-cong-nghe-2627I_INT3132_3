package org.example.backend.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AuthResponse;

public interface AuthService {

    void register(RegisterRequest request);

    void verifyEmail(VerifyEmailRequest request);

    void resendVerification(ResendVerificationRequest request);

    AuthResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    AuthResponse refresh(String rawRefreshToken, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    void logout(String rawRefreshToken, HttpServletResponse httpResponse);

    void logoutAll(Long accountId, HttpServletResponse httpResponse);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(Long accountId, ChangePasswordRequest request);
}
