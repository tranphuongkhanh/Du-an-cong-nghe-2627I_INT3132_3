package org.example.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.request.CreateReviewRequest;
import org.example.backend.dto.response.ApiResponse;
import org.example.backend.dto.response.ReviewResponse;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Đánh giá bác sĩ", description = "Bệnh nhân đánh giá sau buổi khám và bác sĩ xem phản hồi")
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping("/appointments/{id}/review")
    @PreAuthorize("hasRole('PATIENT')")
    @Operation(summary = "Đánh giá bác sĩ sau buổi khám")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CreateReviewRequest request) {
        ReviewResponse review = reviewService.create(principal.getId(), id, request);
        ApiResponse<ReviewResponse> response = ApiResponse.success("Gửi đánh giá thành công", review);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/doctor/reviews")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Xem đánh giá về tôi")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> listForDoctor(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<ReviewResponse> reviews = reviewService.listForDoctor(principal.getId(), pageable);
        ApiResponse<Page<ReviewResponse>> response = ApiResponse.success(reviews);
        return ResponseEntity.ok(response);
    }
}
