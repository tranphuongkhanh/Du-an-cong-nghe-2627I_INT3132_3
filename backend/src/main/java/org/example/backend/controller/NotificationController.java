package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.NotificationResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Thông báo cá nhân", description = "Xem thông báo trong ứng dụng và quản lý trạng thái đã đọc của người dùng hiện tại")
public class NotificationController {
    private final NotificationService service;

    @GetMapping("/me/notifications")
    @Operation(summary = "Danh sách thông báo", description = "Trả về thông báo IN_APP mới nhất, phân trang; truyền unread=true để chỉ lấy thông báo chưa đọc.")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> list(@AuthenticationPrincipal UserPrincipal p,
            @RequestParam(defaultValue = "false") boolean unread,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<NotificationResponse> notifications = service.list(p.getId(), unread, pageable);
        ApiResponse<Page<NotificationResponse>> response = ApiResponse.success(notifications);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me/notifications/unread-count")
    @Operation(summary = "Đếm thông báo chưa đọc")
    public ResponseEntity<ApiResponse<Long>> unreadCount(@AuthenticationPrincipal UserPrincipal p) {
        long unreadCount = service.unreadCount(p.getId());
        ApiResponse<Long> response = ApiResponse.success(unreadCount);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/me/notifications/{id}/read")
    @Operation(summary = "Đánh dấu thông báo đã đọc", description = "Chỉ đánh dấu thông báo IN_APP thuộc tài khoản hiện tại; gọi lặp lại an toàn.")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) {
        NotificationResponse notification = service.markRead(p.getId(), id);
        ApiResponse<NotificationResponse> response = ApiResponse.success("Đã đánh dấu thông báo", notification);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/me/notifications/read-all")
    @Operation(summary = "Đánh dấu tất cả thông báo đã đọc")
    public ResponseEntity<ApiResponse<Integer>> markAllRead(@AuthenticationPrincipal UserPrincipal p) {
        int updatedCount = service.markAllRead(p.getId());
        ApiResponse<Integer> response = ApiResponse.success("Đã đánh dấu tất cả thông báo", updatedCount);
        return ResponseEntity.ok(response);
    }
}
