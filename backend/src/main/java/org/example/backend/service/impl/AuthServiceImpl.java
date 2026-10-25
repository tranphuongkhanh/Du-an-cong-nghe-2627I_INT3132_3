package org.example.backend.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.dto.response.AuthResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.RefreshToken;
import org.example.backend.entity.VerificationToken;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.enums.VerificationTokenType;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.exception.UnauthorizedException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.RefreshTokenRepository;
import org.example.backend.repository.VerificationTokenRepository;
import org.example.backend.security.JwtTokenProvider;
import org.example.backend.security.TokenHashUtils;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AuthService;
import org.example.backend.service.EmailService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";

    private final AccountRepository accountRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final EmailService emailService;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String phone = request.getPhone().trim();

        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email đã được sử dụng trong hệ thống");
        }
        if (accountRepository.existsByPhone(phone)) {
            throw new ConflictException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        // 1. Tạo tài khoản PATIENT, trạng thái PENDING_VERIFY
        Account account = Account.builder()
                .email(email)
                .phone(phone)
                .fullName(request.getFullName().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.PATIENT)
                .status(AccountStatus.PENDING_VERIFY)
                .emailVerified(false)
                .build();
        account = accountRepository.save(account);

        // 2. Tạo hồ sơ SELF mặc định
        LocalDate dob = request.getDob() != null ? request.getDob() : LocalDate.of(2000, 1, 1);
        PatientProfile profile = PatientProfile.builder()
                .account(account)
                .relationship(RelationshipType.SELF)
                .fullName(account.getFullName())
                .phone(account.getPhone())
                .dob(dob)
                .gender(request.getGender())
                .createdBy(account)
                .build();
        patientProfileRepository.save(profile);

        // 3. Tạo token kích hoạt email
        String rawToken = UUID.randomUUID().toString();
        String tokenHash = TokenHashUtils.hash(rawToken);

        VerificationToken verificationToken = VerificationToken.builder()
                .account(account)
                .tokenHash(tokenHash)
                .type(VerificationTokenType.EMAIL_VERIFY)
                .expiresAt(Instant.now().plusMillis(appProperties.getAuth().getVerificationExpirationMs()))
                .build();
        verificationTokenRepository.save(verificationToken);

        // 4. Gửi email xác thực
        emailService.sendVerificationEmail(account.getEmail(), account.getFullName(), rawToken);
    }

    @Override
    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        String tokenHash = TokenHashUtils.hash(request.getToken());

        VerificationToken verificationToken = verificationTokenRepository
                .findByTokenHashAndType(tokenHash, VerificationTokenType.EMAIL_VERIFY)
                .orElseThrow(() -> new BadRequestException("Mã kích hoạt không hợp lệ hoặc không tồn tại"));

        if (verificationToken.getUsedAt() != null) {
            throw new BadRequestException("Mã kích hoạt này đã được sử dụng");
        }

        if (verificationToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Mã kích hoạt đã hết hạn. Vui lòng yêu cầu gửi lại email xác thực");
        }

        verificationToken.setUsedAt(Instant.now());
        verificationTokenRepository.save(verificationToken);

        Account account = verificationToken.getAccount();
        account.setEmailVerified(true);
        if (account.getStatus() == AccountStatus.PENDING_VERIFY) {
            account.setStatus(AccountStatus.ACTIVE);
        }
        accountRepository.save(account);
    }

    @Override
    @Transactional
    public void resendVerification(ResendVerificationRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        Account account = accountRepository.findByEmailIgnoreCase(email).orElse(null);

        // Nếu tài khoản không tồn tại hoặc đã xác thực, không làm gì (đảm bảo an toàn)
        if (account == null || Boolean.TRUE.equals(account.getEmailVerified())) {
            return;
        }

        // Xóa token cũ chưa dùng
        verificationTokenRepository.deleteByAccountIdAndType(account.getId(), VerificationTokenType.EMAIL_VERIFY);

        // Tạo token mới
        String rawToken = UUID.randomUUID().toString();
        String tokenHash = TokenHashUtils.hash(rawToken);

        VerificationToken verificationToken = VerificationToken.builder()
                .account(account)
                .tokenHash(tokenHash)
                .type(VerificationTokenType.EMAIL_VERIFY)
                .expiresAt(Instant.now().plusMillis(appProperties.getAuth().getVerificationExpirationMs()))
                .build();
        verificationTokenRepository.save(verificationToken);

        emailService.sendVerificationEmail(account.getEmail(), account.getFullName(), rawToken);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String identifier = request.getIdentifier().trim();

        Account account = accountRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new BadCredentialsException("Email/số điện thoại hoặc mật khẩu không chính xác"));

        if (!passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            throw new BadCredentialsException("Email/số điện thoại hoặc mật khẩu không chính xác");
        }

        if (account.getStatus() == AccountStatus.LOCKED) {
            throw new BadRequestException("Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên");
        }

        if (account.getStatus() == AccountStatus.PENDING_VERIFY) {
            throw new BadRequestException("Tài khoản chưa được kích hoạt email. Vui lòng kiểm tra hộp thư để xác thực");
        }

        account.setLastLoginAt(Instant.now());
        accountRepository.save(account);

        UserPrincipal principal = UserPrincipal.create(account);
        String accessToken = jwtTokenProvider.generateToken(principal);

        // Tạo Refresh Token mới và familyId mới
        String rawRefreshToken = UUID.randomUUID().toString();
        String familyId = UUID.randomUUID().toString();
        String tokenHash = TokenHashUtils.hash(rawRefreshToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .account(account)
                .tokenHash(tokenHash)
                .familyId(familyId)
                .deviceInfo(httpRequest.getHeader(HttpHeaders.USER_AGENT))
                .ipAddress(getClientIp(httpRequest))
                .expiresAt(Instant.now().plusMillis(appProperties.getJwt().getRefreshExpirationMs()))
                .build();
        refreshTokenRepository.save(refreshToken);

        // Đặt cookie HttpOnly
        setRefreshTokenCookie(httpResponse, rawRefreshToken, appProperties.getJwt().getRefreshExpirationMs());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresInMs(appProperties.getJwt().getExpirationMs())
                .user(AccountResponse.fromEntity(account))
                .build();
    }

    @Override
    @Transactional
    public AuthResponse refresh(String rawRefreshToken, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new UnauthorizedException("Không tìm thấy refresh token trong cookie");
        }

        String tokenHash = TokenHashUtils.hash(rawRefreshToken);
        RefreshToken currentToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Refresh token không tồn tại hoặc không hợp lệ"));

        // Kiểm tra Token Reuse Attack
        if (currentToken.getRevokedAt() != null) {
            // Nghi vấn bị lộ token: Thu hồi toàn bộ chuỗi token trong cùng family
            refreshTokenRepository.revokeAllByFamilyId(currentToken.getFamilyId(), Instant.now());
            clearRefreshTokenCookie(httpResponse);
            throw new UnauthorizedException(
                    "Phát hiện bất thường: Refresh token đã bị thu hồi trước đó. Toàn bộ phiên liên quan đã bị hủy.");
        }

        // Kiểm tra hết hạn
        if (currentToken.getExpiresAt().isBefore(Instant.now())) {
            clearRefreshTokenCookie(httpResponse);
            throw new UnauthorizedException("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
        }

        Account account = currentToken.getAccount();
        if (account.getStatus() != AccountStatus.ACTIVE) {
            clearRefreshTokenCookie(httpResponse);
            throw new UnauthorizedException("Tài khoản không hoạt động hoặc đã bị khóa");
        }

        // Thu hồi token hiện tại (Token Rotation)
        currentToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(currentToken);

        // Cấp Refresh Token mới kế thừa cùng familyId
        String newRawRefreshToken = UUID.randomUUID().toString();
        String newTokenHash = TokenHashUtils.hash(newRawRefreshToken);

        RefreshToken nextToken = RefreshToken.builder()
                .account(account)
                .tokenHash(newTokenHash)
                .familyId(currentToken.getFamilyId())
                .deviceInfo(httpRequest.getHeader(HttpHeaders.USER_AGENT))
                .ipAddress(getClientIp(httpRequest))
                .expiresAt(Instant.now().plusMillis(appProperties.getJwt().getRefreshExpirationMs()))
                .build();
        refreshTokenRepository.save(nextToken);

        // Cập nhật cookie mới
        setRefreshTokenCookie(httpResponse, newRawRefreshToken, appProperties.getJwt().getRefreshExpirationMs());

        // Sinh access token mới
        UserPrincipal principal = UserPrincipal.create(account);
        String accessToken = jwtTokenProvider.generateToken(principal);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresInMs(appProperties.getJwt().getExpirationMs())
                .user(AccountResponse.fromEntity(account))
                .build();
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken, HttpServletResponse httpResponse) {
        if (StringUtils.hasText(rawRefreshToken)) {
            String tokenHash = TokenHashUtils.hash(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
                if (token.getRevokedAt() == null) {
                    token.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(token);
                }
            });
        }
        clearRefreshTokenCookie(httpResponse);
    }

    @Override
    @Transactional
    public void logoutAll(Long accountId, HttpServletResponse httpResponse) {
        refreshTokenRepository.revokeAllByAccountId(accountId, Instant.now());
        clearRefreshTokenCookie(httpResponse);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        Account account = accountRepository.findByEmailIgnoreCase(email).orElse(null);

        // Luôn trả về thành công (202) để không lộ email có tồn tại hay không
        if (account == null) {
            return;
        }

        // Hủy các token reset password cũ
        verificationTokenRepository.deleteByAccountIdAndType(account.getId(), VerificationTokenType.PASSWORD_RESET);

        // Sinh token reset password mới
        String rawToken = UUID.randomUUID().toString();
        String tokenHash = TokenHashUtils.hash(rawToken);

        VerificationToken token = VerificationToken.builder()
                .account(account)
                .tokenHash(tokenHash)
                .type(VerificationTokenType.PASSWORD_RESET)
                .expiresAt(Instant.now().plusMillis(appProperties.getAuth().getResetPasswordExpirationMs()))
                .build();
        verificationTokenRepository.save(token);

        emailService.sendPasswordResetEmail(account.getEmail(), account.getFullName(), rawToken);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenHashUtils.hash(request.getToken());

        VerificationToken verificationToken = verificationTokenRepository
                .findByTokenHashAndType(tokenHash, VerificationTokenType.PASSWORD_RESET)
                .orElseThrow(() -> new BadRequestException("Mã đặt lại mật khẩu không hợp lệ"));

        if (verificationToken.getUsedAt() != null) {
            throw new BadRequestException("Mã đặt lại mật khẩu đã được sử dụng");
        }

        if (verificationToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Mã đặt lại mật khẩu đã hết hạn");
        }

        verificationToken.setUsedAt(Instant.now());
        verificationTokenRepository.save(verificationToken);

        Account account = verificationToken.getAccount();
        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        accountRepository.save(account);

        // Thu hồi toàn bộ phiên đăng nhập của tài khoản này
        refreshTokenRepository.revokeAllByAccountId(account.getId(), Instant.now());
    }

    @Override
    @Transactional
    public void changePassword(Long accountId, ChangePasswordRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin tài khoản"));

        if (!passwordEncoder.matches(request.getOldPassword(), account.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu cũ không chính xác");
        }

        if (passwordEncoder.matches(request.getNewPassword(), account.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu mới không được trùng với mật khẩu cũ");
        }

        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        accountRepository.save(account);

        // Thu hồi mọi phiên đăng nhập để buộc đăng nhập lại
        refreshTokenRepository.revokeAllByAccountId(accountId, Instant.now());
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String token, long maxAgeMs) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(false) // đặt true khi chạy HTTPS trên Production
                .path("/")
                .maxAge(maxAgeMs / 1000)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }
}
