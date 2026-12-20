package org.example.backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.AiAdviceRequest;
import org.example.backend.dto.response.*;
import org.example.backend.dto.response.AiAdviceResponse.*;
import org.example.backend.exception.BadRequestException;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.ai.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class AiConsultationController {
    private final AiAdviceService advice;
    private final AiConversationService history;

    @PostMapping("/ai/specialty-advice")
    public ApiResponse<AiAdviceResponse> send(@AuthenticationPrincipal UserPrincipal user,
                                              @RequestBody @Valid AiAdviceRequest input) {
        return ApiResponse.success(advice.advise(user.getId(), input));
    }

    @GetMapping("/me/ai/profiles")
    public ApiResponse<List<DemoProfile>> profiles(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(advice.demoProfiles(user.getId()));
    }

    @GetMapping("/me/ai/conversations")
    public ApiResponse<List<Summary>> list(@AuthenticationPrincipal UserPrincipal user,
                                            @RequestParam(defaultValue = "0") int page) {
        if (page < 0) throw new BadRequestException("Trang không hợp lệ.");
        return ApiResponse.success(history.list(user.getId(), page));
    }

    @GetMapping("/me/ai/conversations/{id}")
    public ApiResponse<AiAdviceResponse> get(@AuthenticationPrincipal UserPrincipal user, @PathVariable long id) {
        return ApiResponse.success(history.detail(user.getId(), id));
    }

    @GetMapping("/me/ai/conversations/{id}/availability")
    public ApiResponse<List<Option>> refresh(@AuthenticationPrincipal UserPrincipal user, @PathVariable long id) {
        return ApiResponse.success(history.options(history.get(user.getId(), id)));
    }

    @DeleteMapping("/me/ai/conversations/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable long id) {
        history.delete(user.getId(), id);
        return ApiResponse.message("Đã xóa cuộc trò chuyện.");
    }
}
