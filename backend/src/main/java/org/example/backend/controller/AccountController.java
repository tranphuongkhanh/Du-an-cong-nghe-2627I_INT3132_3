package org.example.backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.UpdateProfileRequest;
import org.example.backend.dto.response.AccountResponse;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public ResponseEntity<ApiResponse<AccountResponse>> getMe(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        AccountResponse response = accountService.getMe(userPrincipal.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping
    public ResponseEntity<ApiResponse<AccountResponse>> updateMe(@AuthenticationPrincipal UserPrincipal userPrincipal,
                                                                 @Valid @RequestBody UpdateProfileRequest request) {
        AccountResponse response = accountService.updateMe(userPrincipal.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thông tin thành công", response));
    }
}
