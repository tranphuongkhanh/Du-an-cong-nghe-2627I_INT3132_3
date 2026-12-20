package org.example.backend.service;

import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.UpdateProfileRequest;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.VerificationToken;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.VerificationTokenRepository;
import org.example.backend.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PatientProfileRepository patientProfileRepository;

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private AppProperties appProperties;

    @InjectMocks
    private AccountServiceImpl accountService;

    private Account account;
    private PatientProfile selfProfile;

    @BeforeEach
    void setUp() {
        AppProperties.Auth authProps = new AppProperties.Auth();
        lenient().when(appProperties.getAuth()).thenReturn(authProps);

        account = Account.builder()
                .id(1L)
                .email("user@example.com")
                .phone("0901234567")
                .fullName("Nguyễn Văn A")
                .role(Role.PATIENT)
                .status(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();

        selfProfile = PatientProfile.builder()
                .id(10L)
                .account(account)
                .relationship(RelationshipType.SELF)
                .fullName("Nguyễn Văn A")
                .phone("0901234567")
                .build();
    }

    @Test
    @DisplayName("Lấy thông tin tài khoản thành công")
    void getMe_Success() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        AccountResponse response = accountService.getMe(1L);

        assertNotNull(response);
        assertEquals("user@example.com", response.getEmail());
        assertEquals("Nguyễn Văn A", response.getFullName());
    }

    @Test
    @DisplayName("Cập nhật họ tên thành công: đồng bộ với hồ sơ SELF")
    void updateMe_FullName_Success() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(patientProfileRepository.findByAccountIdAndRelationship(1L, RelationshipType.SELF))
                .thenReturn(Optional.of(selfProfile));
        when(accountRepository.save(any(Account.class))).thenReturn(account);

        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .fullName("Nguyễn Văn B")
                .build();

        AccountResponse response = accountService.updateMe(1L, request);

        assertEquals("Nguyễn Văn B", account.getFullName());
        assertEquals("Nguyễn Văn B", selfProfile.getFullName());
        verify(patientProfileRepository).save(selfProfile);
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("Cập nhật email trùng với tài khoản khác -> Ném lỗi ConflictException")
    void updateMe_DuplicateEmail_ThrowsConflict() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(true);

        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .email("new@example.com")
                .build();

        assertThrows(ConflictException.class, () -> accountService.updateMe(1L, request));
    }
}
