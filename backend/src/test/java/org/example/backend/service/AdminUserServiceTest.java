package org.example.backend.service;

import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.RefreshTokenRepository;
import org.example.backend.service.impl.AdminUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserServiceImpl adminUserService;

    private Account receptionistAccount;
    private Account patientAccount;

    @BeforeEach
    void setUp() {
        receptionistAccount = Account.builder()
                .id(20L)
                .email("reception@hospital.com")
                .phone("0933445566")
                .fullName("Lễ Tân A")
                .role(Role.RECEPTIONIST)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        patientAccount = Account.builder()
                .id(21L)
                .email("patient@example.com")
                .phone("0911223344")
                .fullName("Bệnh Nhân B")
                .role(Role.PATIENT)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    @DisplayName("createStaff - Thành công - Tạo tài khoản RECEPTIONIST")
    void createStaff_Success() {
        CreateStaffRequest request = CreateStaffRequest.builder()
                .email("reception@hospital.com")
                .phone("0933445566")
                .password("Password@123")
                .fullName("Lễ Tân A")
                .role(Role.RECEPTIONIST)
                .build();

        when(accountRepository.existsByEmailIgnoreCase("reception@hospital.com")).thenReturn(false);
        when(accountRepository.existsByPhone("0933445566")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("hashedPassword");
        when(accountRepository.save(any(Account.class))).thenReturn(receptionistAccount);

        AccountResponse response = adminUserService.createStaff(request);

        assertNotNull(response);
        assertEquals(Role.RECEPTIONIST, response.getRole());
        assertEquals("Lễ Tân A", response.getFullName());
        assertTrue(response.getEmailVerified());
    }

    @Test
    @DisplayName("createStaff - Role không hợp lệ (PATIENT/DOCTOR) - Ném BadRequestException")
    void createStaff_InvalidRole_ThrowsBadRequestException() {
        CreateStaffRequest request = CreateStaffRequest.builder()
                .email("test@example.com")
                .phone("0933445566")
                .password("Password@123")
                .fullName("Test")
                .role(Role.PATIENT)
                .build();

        assertThrows(BadRequestException.class, () -> adminUserService.createStaff(request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("getAllUsers - Không có bộ lọc - Trả về tất cả")
    void getAllUsers_WithoutFilters_ReturnsAll() {
        when(accountRepository.findAllByOrderByIdDesc()).thenReturn(List.of(receptionistAccount, patientAccount));

        List<AccountResponse> response = adminUserService.getAllUsers(null, null, null);

        assertEquals(2, response.size());
    }

    @Test
    @DisplayName("updateAccountStatus - Khóa tài khoản - Thu hồi toàn bộ refresh token")
    void updateAccountStatus_Lock_RevokesTokens() {
        UpdateAccountStatusRequest request = UpdateAccountStatusRequest.builder()
                .status(AccountStatus.LOCKED)
                .build();

        when(accountRepository.findById(21L)).thenReturn(Optional.of(patientAccount));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = adminUserService.updateAccountStatus(1L, 21L, request);

        assertEquals(AccountStatus.LOCKED, response.getStatus());
        verify(refreshTokenRepository).revokeAllByAccountId(eq(21L), any(Instant.class));
    }

    @Test
    @DisplayName("updateAccountStatus - Tự khóa tài khoản chính mình - Ném BadRequestException")
    void updateAccountStatus_SelfLock_ThrowsBadRequestException() {
        UpdateAccountStatusRequest request = UpdateAccountStatusRequest.builder()
                .status(AccountStatus.LOCKED)
                .build();

        assertThrows(BadRequestException.class, () -> adminUserService.updateAccountStatus(1L, 1L, request));
        verify(accountRepository, never()).findById(any());
    }

    @Test
    @DisplayName("resetUserPassword - Thành công - Mã hóa mật khẩu và thu hồi refresh token")
    void resetUserPassword_Success() {
        AdminResetPasswordRequest request = AdminResetPasswordRequest.builder()
                .newPassword("NewPassword@456")
                .build();

        when(accountRepository.findById(21L)).thenReturn(Optional.of(patientAccount));
        when(passwordEncoder.encode("NewPassword@456")).thenReturn("newHashedPassword");

        adminUserService.resetUserPassword(1L, 21L, request);

        assertEquals("newHashedPassword", patientAccount.getPasswordHash());
        verify(refreshTokenRepository).revokeAllByAccountId(eq(21L), any(Instant.class));
        verify(accountRepository).save(patientAccount);
    }

    @Test
    @DisplayName("updateAccountRole - Thành công - Đổi vai trò và thu hồi refresh token")
    void updateAccountRole_Success() {
        UpdateRoleRequest request = UpdateRoleRequest.builder()
                .role(Role.ADMIN)
                .build();

        when(accountRepository.findById(20L)).thenReturn(Optional.of(receptionistAccount));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = adminUserService.updateAccountRole(1L, 20L, request);

        assertEquals(Role.ADMIN, response.getRole());
        verify(refreshTokenRepository).revokeAllByAccountId(eq(20L), any(Instant.class));
    }

    @Test
    @DisplayName("updateAccountRole - Tự thu hồi quyền ADMIN của chính mình - Ném BadRequestException")
    void updateAccountRole_SelfDemote_ThrowsBadRequestException() {
        UpdateRoleRequest request = UpdateRoleRequest.builder()
                .role(Role.PATIENT)
                .build();

        assertThrows(BadRequestException.class, () -> adminUserService.updateAccountRole(1L, 1L, request));
        verify(accountRepository, never()).findById(any());
    }
}
