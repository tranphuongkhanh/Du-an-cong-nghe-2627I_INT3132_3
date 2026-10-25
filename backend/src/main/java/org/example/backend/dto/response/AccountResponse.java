package org.example.backend.dto.response;

import lombok.*;
import org.example.backend.entity.Account;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountResponse {

    private Long id;
    private String email;
    private String phone;
    private String fullName;
    private Role role;
    private AccountStatus status;
    private Boolean emailVerified;
    private Instant lastLoginAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static AccountResponse fromEntity(Account account) {
        if (account == null) return null;
        return AccountResponse.builder()
                .id(account.getId())
                .email(account.getEmail())
                .phone(account.getPhone())
                .fullName(account.getFullName())
                .role(account.getRole())
                .status(account.getStatus())
                .emailVerified(account.getEmailVerified())
                .lastLoginAt(account.getLastLoginAt())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
