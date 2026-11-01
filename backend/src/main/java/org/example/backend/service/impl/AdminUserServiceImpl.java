package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.Role;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.RefreshTokenRepository;
import org.example.backend.service.AdminUserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AccountRepository accountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AccountResponse createStaff(CreateStaffRequest request) {
        if (request.getRole() != Role.RECEPTIONIST && request.getRole() != Role.ADMIN) {
            throw new BadRequestException("API này chỉ dùng để tạo tài khoản nhân viên có vai trò RECEPTIONIST hoặc ADMIN. Để tạo bác sĩ vui lòng dùng API /admin/doctors.");
        }

        String email = request.getEmail().trim().toLowerCase();
        String phone = request.getPhone().trim();

        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email đã được sử dụng trong hệ thống");
        }
        if (accountRepository.existsByPhone(phone)) {
            throw new ConflictException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        Account account = Account.builder()
                .email(email)
                .phone(phone)
                .fullName(request.getFullName().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(request.getStatus() != null ? request.getStatus() : AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();

        Account saved = accountRepository.save(account);
        return AccountResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountResponse> getAllUsers(Role role, AccountStatus status, String keyword) {
        String trimmedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Account> accounts;

        if (trimmedKeyword != null) {
            if (role != null && status != null) {
                accounts = accountRepository.searchByKeywordAndRoleAndStatus(trimmedKeyword, role, status);
            } else if (role != null) {
                accounts = accountRepository.searchByKeywordAndRole(trimmedKeyword, role);
            } else if (status != null) {
                accounts = accountRepository.searchByKeywordAndStatus(trimmedKeyword, status);
            } else {
                accounts = accountRepository.searchByKeyword(trimmedKeyword);
            }
        } else {
            if (role != null && status != null) {
                accounts = accountRepository.findByRoleAndStatusOrderByIdDesc(role, status);
            } else if (role != null) {
                accounts = accountRepository.findByRoleOrderByIdDesc(role);
            } else if (status != null) {
                accounts = accountRepository.findByStatusOrderByIdDesc(status);
            } else {
                accounts = accountRepository.findAllByOrderByIdDesc();
            }
        }

        return accounts.stream()
                .map(AccountResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getUserById(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + id));
        return AccountResponse.fromEntity(account);
    }

    @Override
    @Transactional
    public AccountResponse updateAccountStatus(Long currentAdminId, Long targetAccountId, UpdateAccountStatusRequest request) {
        if (currentAdminId != null && currentAdminId.equals(targetAccountId) && request.getStatus() == AccountStatus.LOCKED) {
            throw new BadRequestException("Bạn không thể tự khóa tài khoản của chính mình");
        }

        Account account = accountRepository.findById(targetAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + targetAccountId));

        account.setStatus(request.getStatus());

        // Nếu khóa tài khoản, thu hồi toàn bộ refresh token hiện có
        if (request.getStatus() == AccountStatus.LOCKED) {
            refreshTokenRepository.revokeAllByAccountId(account.getId(), Instant.now());
        }

        Account saved = accountRepository.save(account);
        return AccountResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void resetUserPassword(Long currentAdminId, Long targetAccountId, AdminResetPasswordRequest request) {
        Account account = accountRepository.findById(targetAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + targetAccountId));

        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        refreshTokenRepository.revokeAllByAccountId(account.getId(), Instant.now());
        accountRepository.save(account);
    }

    @Override
    @Transactional
    public AccountResponse updateAccountRole(Long currentAdminId, Long targetAccountId, UpdateRoleRequest request) {
        if (currentAdminId != null && currentAdminId.equals(targetAccountId) && request.getRole() != Role.ADMIN) {
            throw new BadRequestException("Bạn không thể tự thu hồi quyền ADMIN của chính mình");
        }

        Account account = accountRepository.findById(targetAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + targetAccountId));

        if (request.getRole() == Role.DOCTOR && account.getRole() != Role.DOCTOR) {
            throw new BadRequestException("Để gán vai trò bác sĩ, vui lòng sử dụng API tạo bác sĩ /admin/doctors để khởi tạo đầy đủ hồ sơ chuyên môn");
        }

        account.setRole(request.getRole());
        refreshTokenRepository.revokeAllByAccountId(account.getId(), Instant.now());
        Account saved = accountRepository.save(account);
        return AccountResponse.fromEntity(saved);
    }
}
