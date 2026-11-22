package org.example.backend.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.*;
import org.example.backend.security.UserPrincipal;
import org.example.backend.service.SepayPaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Thanh toán", description = "Tạo giao dịch SePay, tra cứu trạng thái và tiếp nhận kết quả thanh toán")
public class PaymentController {
    private final SepayPaymentService service;

    @PostMapping("/appointments/{id}/payments")
    @Operation(summary = "Tạo giao dịch thanh toán SePay",
            description = "Tạo giao dịch online cho lịch PENDING còn hạn giữ chỗ. Số tiền lấy từ phí lịch hẹn; trả paymentUrl đến trang checkout SePay (có thể hiển thị QR theo phương thức đã bật).")
    @PreAuthorize("hasRole('PATIENT')")
    @SecurityRequirement(name = "BearerAuth")
    public ResponseEntity<ApiResponse<PaymentCreateResponse>> create(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Đã tạo giao dịch thanh toán",
                service.create(principal.getId(), id)));
    }

    @GetMapping("/payments/{id}")
    @Operation(summary = "Tra cứu giao dịch thanh toán",
            description = "Trả trạng thái giao dịch thuộc lịch hẹn của bệnh nhân đang đăng nhập.")
    @PreAuthorize("hasRole('PATIENT')")
    @SecurityRequirement(name = "BearerAuth")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.getMine(principal.getId(), id)));
    }

    @GetMapping("/me/payments")
    @Operation(summary = "Lịch sử thanh toán của tôi",
            description = "Liệt kê các giao dịch thanh toán gắn với hồ sơ thuộc tài khoản bệnh nhân đang đăng nhập, mới nhất trước.")
    @PreAuthorize("hasRole('PATIENT')")
    @SecurityRequirement(name = "BearerAuth")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(service.listMine(principal.getId())));
    }

    @PostMapping(value = "/payments/ipn/sepay", consumes = "application/json")
    @Operation(summary = "SePay IPN callback",
            description = "Endpoint server-to-server cho SePay. Kiểm tra X-Secret-Key, mã hóa đơn, số tiền, tiền tệ và trạng thái giao dịch; xử lý idempotent, không yêu cầu JWT.")
    public ResponseEntity<Map<String,Boolean>> ipn(@RequestBody Map<String,Object> body,
            @RequestHeader(value = "X-Secret-Key", required = false) String ipnSecret) {
        service.processIpn(body, ipnSecret);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping({"/payments/callback/sepay", "/payments/callback/sepay/success"})
    @Operation(summary = "SePay browser return thành công",
            description = "Redirect về frontend sau checkout. Tham số callback chỉ để hiển thị; trạng thái thanh toán phải đọc lại từ API.")
    public RedirectView browserReturn(@RequestParam(required = false) String txnRef) {
        RedirectView redirect = new RedirectView(service.browserReturn(txnRef, "success"));
        redirect.setStatusCode(HttpStatus.FOUND);
        return redirect;
    }

    @GetMapping("/payments/callback/sepay/error")
    @Operation(summary = "SePay browser return thất bại")
    public RedirectView browserError(@RequestParam(required = false) String txnRef) {
        RedirectView redirect = new RedirectView(service.browserReturn(txnRef, "failed"));
        redirect.setStatusCode(HttpStatus.FOUND); return redirect;
    }

    @GetMapping("/payments/callback/sepay/cancel")
    @Operation(summary = "SePay browser return khi khách hủy")
    public RedirectView browserCancel(@RequestParam(required = false) String txnRef) {
        RedirectView redirect = new RedirectView(service.browserReturn(txnRef, "cancelled"));
        redirect.setStatusCode(HttpStatus.FOUND); return redirect;
    }
}
