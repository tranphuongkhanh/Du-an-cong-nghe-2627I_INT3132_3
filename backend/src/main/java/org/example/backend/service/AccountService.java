package org.example.backend.service;

import org.example.backend.dto.request.UpdateProfileRequest;
import org.example.backend.dto.response.AccountResponse;

public interface AccountService {

    AccountResponse getMe(Long accountId);

    AccountResponse updateMe(Long accountId, UpdateProfileRequest request);
}
