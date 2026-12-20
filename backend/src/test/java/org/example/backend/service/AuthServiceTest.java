package org.example.backend.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.LoginRequest;
import org.example.backend.dto.request.RegisterRequest;
import org.example.backend.dto.request.VerifyEmailRequest;
import org.example.backend.dto.response.AuthResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.RefreshToken;
import org.example.backend.entity.VerificationToken;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.enums.VerificationTokenType;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.UnauthorizedException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.RefreshTokenRepository;
import org.example.backend.repository.VerificationTokenRepository;
import org.example.backend.security.JwtTokenProvider;
import org.example.backend.security.TokenHashUtils;
import org.example.backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

        @Mock
        private AccountRepository accountRepository;

        @Mock
        private PatientProfileRepository patientProfileRepository;

        @Mock
        private RefreshTokenRepository refreshTokenRepository;

        @Mock
        private VerificationTokenRepository verificationTokenRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private JwtTokenProvider jwtTokenProvider;

        @Mock
        private EmailService emailService;

        @Mock
        private AppProperties appProperties;

        @Mock
        private HttpServletRequest httpRequest;

        @Mock
        private HttpServletResponse httpResponse;

        @InjectMocks
        private AuthServiceImpl authService;

        private AppProperties.Jwt jwtProps;
        private AppProperties.Auth authProps;

        @BeforeEach
        void setUp() {
                jwtProps = new AppProperties.Jwt();
                authProps = new AppProperties.Auth();
                lenient().when(appProperties.getJwt()).thenReturn(jwtProps);
                lenient().when(appProperties.getAuth()).thenReturn(authProps);
        }

        @Test
        @DisplayName("Đăng ký tạo tài khoản đang hoạt động và hồ sơ SELF ngay")
        void register_ActivatesAccountAndCreatesSelfProfile() {
                RegisterRequest request = RegisterRequest.builder()
                                .email("test@example.com")
                                .phone("0901234567")
                                .fullName("Nguyễn Văn A")
                                .password("password123")
                                .build();

                when(accountRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
                when(accountRepository.existsByPhone(anyString())).thenReturn(false);
                when(passwordEncoder.encode(anyString())).thenReturn("hashed_password");
                when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
                        Account acc = invocation.getArgument(0);
                        acc.setId(1L);
                        return acc;
                });

                authService.register(request);

                var accountCaptor = ArgumentCaptor.forClass(Account.class);
                verify(accountRepository).save(accountCaptor.capture());
                Account account = accountCaptor.getValue();
                assertEquals(Role.PATIENT, account.getRole());
                assertEquals(AccountStatus.ACTIVE, account.getStatus());
                assertTrue(account.getEmailVerified());

                var profileCaptor = ArgumentCaptor.forClass(PatientProfile.class);
                verify(patientProfileRepository).save(profileCaptor.capture());
                PatientProfile profile = profileCaptor.getValue();
                assertEquals(RelationshipType.SELF, profile.getRelationship());
                assertSame(account, profile.getAccount());
                verifyNoInteractions(verificationTokenRepository, emailService);
        }

        @Test
        @DisplayName("Đăng ký thất bại khi email đã tồn tại")
        void register_DuplicateEmail_ThrowsConflict() {
                RegisterRequest request = RegisterRequest.builder()
                                .email("test@example.com")
                                .phone("0901234567")
                                .fullName("Nguyễn Văn A")
                                .password("password123")
                                .build();

                when(accountRepository.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);

                assertThrows(ConflictException.class, () -> authService.register(request));
                verify(accountRepository, never()).save(any(Account.class));
        }

        @Test
        @DisplayName("Đăng nhập thành công: Trả accessToken và set cookie refreshToken")
        void login_Success() {
                LoginRequest request = LoginRequest.builder()
                                .identifier("test@example.com")
                                .password("password123")
                                .build();

                Account account = Account.builder()
                                .id(1L)
                                .email("test@example.com")
                                .phone("0901234567")
                                .fullName("Nguyễn Văn A")
                                .passwordHash("hashed_password")
                                .role(Role.PATIENT)
                                .status(AccountStatus.ACTIVE)
                                .emailVerified(true)
                                .build();

                when(accountRepository.findByIdentifier("test@example.com")).thenReturn(Optional.of(account));
                when(passwordEncoder.matches("password123", "hashed_password")).thenReturn(true);
                when(jwtTokenProvider.generateToken(any())).thenReturn("mock.jwt.token");

                AuthResponse response = authService.login(request, httpRequest, httpResponse);

                assertNotNull(response);
                assertEquals("mock.jwt.token", response.getAccessToken());
                assertEquals("Bearer", response.getTokenType());
                verify(refreshTokenRepository).save(any(RefreshToken.class));
                verify(httpResponse).addHeader(eq("Set-Cookie"), contains("refreshToken="));
        }

        @Test
        @DisplayName("Đăng nhập bằng mật khẩu đúng kích hoạt tài khoản cũ đang chờ xác minh")
        void login_PendingVerify_ActivatesLegacyAccount() {
                LoginRequest request = LoginRequest.builder()
                                .identifier("test@example.com")
                                .password("password123")
                                .build();

                Account account = Account.builder()
                                .id(1L)
                                .email("test@example.com")
                                .passwordHash("hashed_password")
                                .role(Role.PATIENT)
                                .status(AccountStatus.PENDING_VERIFY)
                                .emailVerified(false)
                                .build();

                when(accountRepository.findByIdentifier("test@example.com")).thenReturn(Optional.of(account));
                when(passwordEncoder.matches("password123", "hashed_password")).thenReturn(true);
                when(jwtTokenProvider.generateToken(any())).thenReturn("mock.jwt.token");

                AuthResponse response = authService.login(request, httpRequest, httpResponse);

                assertEquals(AccountStatus.ACTIVE, account.getStatus());
                assertTrue(account.getEmailVerified());
                verify(accountRepository).save(account);
                assertEquals("mock.jwt.token", response.getAccessToken());
                verify(refreshTokenRepository).save(any(RefreshToken.class));
                verify(httpResponse).addHeader(eq("Set-Cookie"), contains("refreshToken="));
        }

        @Test
        @DisplayName("Refresh Token: Phát hiện token đã bị thu hồi (Token Reuse Attack) -> Thu hồi cả chuỗi family")
        void refresh_TokenReused_RevokesFamily() {
                String rawToken = "old-revoked-token";
                String tokenHash = TokenHashUtils.hash(rawToken);

                RefreshToken tokenInDb = RefreshToken.builder()
                                .id(10L)
                                .tokenHash(tokenHash)
                                .familyId("family-uuid-123")
                                .revokedAt(Instant.now().minusSeconds(60)) // Đã bị thu hồi
                                .expiresAt(Instant.now().plusSeconds(3600))
                                .build();

                when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(tokenInDb));

                assertThrows(UnauthorizedException.class,
                                () -> authService.refresh(rawToken, httpRequest, httpResponse));
                verify(refreshTokenRepository).revokeAllByFamilyId(eq("family-uuid-123"), any(Instant.class));
        }

        @Test
        @DisplayName("Xác thực email thành công: Cập nhật email_verified = true và status = ACTIVE")
        void verifyEmail_Success() {
                String rawToken = "valid-token";
                String tokenHash = TokenHashUtils.hash(rawToken);

                Account account = Account.builder()
                                .id(1L)
                                .email("test@example.com")
                                .status(AccountStatus.PENDING_VERIFY)
                                .emailVerified(false)
                                .build();

                VerificationToken vt = VerificationToken.builder()
                                .id(5L)
                                .account(account)
                                .tokenHash(tokenHash)
                                .type(VerificationTokenType.EMAIL_VERIFY)
                                .expiresAt(Instant.now().plusSeconds(3600))
                                .build();

                when(verificationTokenRepository.findByTokenHashAndType(tokenHash, VerificationTokenType.EMAIL_VERIFY))
                                .thenReturn(Optional.of(vt));

                authService.verifyEmail(VerifyEmailRequest.builder().token(rawToken).build());

                assertTrue(account.getEmailVerified());
                assertEquals(AccountStatus.ACTIVE, account.getStatus());
                assertNotNull(vt.getUsedAt());
                verify(accountRepository).save(account);
        }
}
