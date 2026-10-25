package org.example.backend.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.request.UpdateProfileRequest;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.entity.Account;
import org.example.backend.entity.PatientProfile;
import org.example.backend.entity.VerificationToken;
import org.example.backend.enums.RelationshipType;
import org.example.backend.enums.VerificationTokenType;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AccountRepository;
import org.example.backend.repository.PatientProfileRepository;
import org.example.backend.repository.VerificationTokenRepository;
import org.example.backend.security.TokenHashUtils;
import org.example.backend.service.AccountService;
import org.example.backend.service.EmailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final EmailService emailService;
    private final AppProperties appProperties;

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getMe(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin tài khoản"));
        return AccountResponse.fromEntity(account);
    }

    @Override
    @Transactional
    public AccountResponse updateMe(Long accountId, UpdateProfileRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin tài khoản"));

        PatientProfile selfProfile = patientProfileRepository
                .findByAccountIdAndRelationship(accountId, RelationshipType.SELF)
                .orElse(null);

        // 1. Cập nhật họ tên
        if (StringUtils.hasText(request.getFullName())) {
            String newFullName = request.getFullName().trim();
            account.setFullName(newFullName);
            if (selfProfile != null) {
                selfProfile.setFullName(newFullName);
            }
        }

        // 2. Cập nhật số điện thoại
        if (StringUtils.hasText(request.getPhone())) {
            String newPhone = request.getPhone().trim();
            if (!newPhone.equals(account.getPhone())) {
                if (accountRepository.existsByPhone(newPhone)) {
                    throw new ConflictException("Số điện thoại này đã được sử dụng bởi tài khoản khác");
                }
                account.setPhone(newPhone);
                if (selfProfile != null) {
                    selfProfile.setPhone(newPhone);
                }
            }
        }

        // 3. Cập nhật email (yêu cầu xác thực lại nếu đổi email)
        if (StringUtils.hasText(request.getEmail())) {
            String newEmail = request.getEmail().trim().toLowerCase();
            if (!newEmail.equalsIgnoreCase(account.getEmail())) {
                if (accountRepository.existsByEmailIgnoreCase(newEmail)) {
                    throw new ConflictException("Email này đã được sử dụng bởi tài khoản khác");
                }
                account.setEmail(newEmail);
                account.setEmailVerified(false);

                // Hủy các token cũ
                verificationTokenRepository.deleteByAccountIdAndType(account.getId(),
                        VerificationTokenType.EMAIL_VERIFY);

                // Sinh token xác thực mới
                String rawToken = UUID.randomUUID().toString();
                String tokenHash = TokenHashUtils.hash(rawToken);

                VerificationToken token = VerificationToken.builder()
                        .account(account)
                        .tokenHash(tokenHash)
                        .type(VerificationTokenType.EMAIL_VERIFY)
                        .expiresAt(Instant.now().plusMillis(appProperties.getAuth().getVerificationExpirationMs()))
                        .build();
                verificationTokenRepository.save(token);

                emailService.sendVerificationEmail(account.getEmail(), account.getFullName(), rawToken);
            }
        }

        if (selfProfile != null) {
            patientProfileRepository.save(selfProfile);
        }
        Account savedAccount = accountRepository.save(account);

        return AccountResponse.fromEntity(savedAccount);
    }
}
