package org.example.backend.service;

import org.example.backend.dto.request.*;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.enums.AccountStatus;
import org.example.backend.enums.Role;

import java.util.List;

public interface AdminUserService {

    AccountResponse createStaff(CreateStaffRequest request);

    List<AccountResponse> getAllUsers(Role role, AccountStatus status, String keyword);

    AccountResponse getUserById(Long id);

    AccountResponse updateAccountStatus(Long currentAdminId, Long targetAccountId, UpdateAccountStatusRequest request);

    void resetUserPassword(Long currentAdminId, Long targetAccountId, AdminResetPasswordRequest request);

    AccountResponse updateAccountRole(Long currentAdminId, Long targetAccountId, UpdateRoleRequest request);
}
