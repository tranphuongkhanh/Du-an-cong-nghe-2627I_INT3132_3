package org.example.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.response.PaymentCreateResponse;
import org.example.backend.dto.response.PaymentResponse;
import org.example.backend.entity.Appointment;
import org.example.backend.entity.Payment;
import org.example.backend.entity.Refund;
import org.example.backend.enums.*;
import org.example.backend.exception.ConflictException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SepayPaymentService {
    private static final List<String> SIGNED_FIELDS = List.of("order_amount", "merchant", "currency", "operation",
            "order_description", "order_invoice_number", "customer_id", "payment_method", "success_url", "error_url", "cancel_url");
    private final AppProperties properties;
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final TimeSlotRepository slots;
    private final ObjectMapper objectMapper;
    private final RefundRepository refunds;
    private final AppointmentHoldExpirationService expiration;

    @Transactional
    public PaymentCreateResponse create(Long accountId, Long appointmentId) {
        var appointment = appointments.findOwnedByIdForUpdate(appointmentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        if (appointment.getStatus() != AppointmentStatus.PENDING || appointment.getHoldExpiresAt() == null
                || appointment.isHoldExpired(Instant.now()))
            throw new ConflictException("Lịch hẹn không còn trong thời hạn thanh toán");
        if (appointment.getFee() == null || appointment.getFee().signum() <= 0)
            throw new ConflictException("Số tiền lịch hẹn không hợp lệ để thanh toán online");
        if (payments.existsByAppointmentIdAndStatus(appointmentId, PaymentStatus.PAID))
            throw new ConflictException("Lịch hẹn đã được thanh toán");
        var cfg = properties.getSepay();
        if (blank(cfg.getMerchantId()) || blank(cfg.getSecretKey()) || blank(cfg.getIpnSecretKey())
                || !httpUrl(cfg.getCheckoutUrl(), true) || !httpUrl(cfg.getSuccessUrl(), false)
                || !httpUrl(cfg.getErrorUrl(), false) || !httpUrl(cfg.getCancelUrl(), false)) {
            log.warn("SePay checkout disabled: check merchant ID, signing key, IPN key and checkout/return URLs");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cổng thanh toán chưa được cấu hình đầy đủ. Vui lòng liên hệ quản trị viên.");
        }

        Payment payment = payments.findFirstByAppointmentIdAndMethodAndStatusOrderByIdAsc(
                appointmentId, PaymentMethod.ONLINE, PaymentStatus.PENDING).orElseGet(() -> {
            String invoice = "APT" + appointmentId + "P" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            return payments.save(Payment.builder().appointment(appointment).amount(appointment.getFee())
                    .method(PaymentMethod.ONLINE).gateway("SEPAY").status(PaymentStatus.PENDING).txnRef(invoice).build());
        });
        if (!"SEPAY".equals(payment.getGateway()) || payment.getAmount().compareTo(appointment.getFee()) != 0) {
            throw new ConflictException("Lịch hẹn đang có giao dịch thanh toán chờ xử lý");
        }

        String invoice = payment.getTxnRef();
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("order_amount", payment.getAmount().stripTrailingZeros().toPlainString());
        fields.put("merchant", cfg.getMerchantId());
        fields.put("currency", "VND");
        fields.put("operation", "PURCHASE");
        fields.put("order_description", "Thanh toan lich hen " + appointmentId);
        fields.put("order_invoice_number", invoice);
        fields.put("payment_method", "BANK_TRANSFER");
        fields.put("success_url", appendParam(cfg.getSuccessUrl(), "txnRef", invoice));
        fields.put("error_url", appendParam(cfg.getErrorUrl(), "txnRef", invoice));
        fields.put("cancel_url", appendParam(cfg.getCancelUrl(), "txnRef", invoice));
        fields.put("signature", sign(fields, cfg.getSecretKey()));

        return PaymentCreateResponse.builder().paymentId(payment.getId()).appointmentId(appointmentId)
                .amount(payment.getAmount()).paymentUrl(cfg.getCheckoutUrl()).checkoutFields(fields)
                .expiresAt(appointment.getHoldExpiresAt()).build();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getMine(Long accountId, Long paymentId) {
        return PaymentResponse.fromEntity(payments.findByIdAndAppointmentPatientProfileAccountId(paymentId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch")));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listMine(Long accountId) {
        return payments.findByAppointmentPatientProfileAccountIdOrderByCreatedAtDesc(accountId).stream().map(PaymentResponse::fromEntity).toList();
    }

    @Transactional
    public void processIpn(Map<String,Object> body, String ipnSecret) {
        var cfg = properties.getSepay();
        if (blank(cfg.getIpnSecretKey()) || !constantTimeEquals(cfg.getIpnSecretKey(), ipnSecret))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid SePay IPN secret");
        if (!"ORDER_PAID".equals(body.get("notification_type"))) return;
        Map<String,Object> order = asMap(body.get("order"));
        Map<String,Object> tx = asMap(body.get("transaction"));
        String invoice = string(order.get("order_invoice_number"));
        Long appointmentId = payments.findAppointmentIdByTxnRef(invoice)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        var appointment = appointments.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch hẹn"));
        Payment p = payments.findByTxnRefForUpdate(invoice).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
        if (!"SEPAY".equals(p.getGateway()) || p.getMethod() != PaymentMethod.ONLINE) throw new ConflictException("Giao dịch không thuộc SePay");
        BigDecimal amount = decimal(order.get("order_amount"));
        BigDecimal transactionAmount = decimal(tx.get("transaction_amount"));
        if (amount.compareTo(p.getAmount()) != 0 || transactionAmount.compareTo(p.getAmount()) != 0
                || !"VND".equals(order.get("order_currency")) || !"VND".equals(tx.get("transaction_currency")))
            throw new ConflictException("Số tiền hoặc đơn vị tiền tệ IPN không khớp");
        if (p.getStatus() != PaymentStatus.PENDING) return;
        try { p.setGatewayResponse(objectMapper.writeValueAsString(body)); }
        catch (Exception e) { throw new IllegalStateException("Không thể lưu phản hồi SePay", e); }
        if (!"CAPTURED".equals(order.get("order_status")) || !"APPROVED".equals(tx.get("transaction_status"))) {
            p.setStatus(PaymentStatus.FAILED);
            return;
        }
        Instant receivedAt = Instant.now();
        boolean expired = appointment.isHoldExpired(receivedAt);
        boolean timedOut = appointment.getStatus() == AppointmentStatus.CANCELLED
                && Appointment.PAYMENT_TIMEOUT.equals(appointment.getCancelReason());
        if (!expired && !timedOut && (appointment.getStatus() != AppointmentStatus.PENDING
                || appointment.getHoldExpiresAt() == null)) {
            p.setStatus(PaymentStatus.FAILED);
            return;
        }
        String transactionId = string(tx.get("transaction_id"));
        if (blank(transactionId)) throw new ConflictException("Thiếu mã giao dịch SePay");
        // A captured payment is a real receipt even if the reservation has already expired.
        p.setStatus(PaymentStatus.PAID);
        p.setPaidAt(receivedAt);
        p.setGatewayTxnNo(transactionId);
        if (expired || timedOut) {
            if (expired) expiration.expireLocked(appointment, receivedAt);
            // Save with the receipt under the same locks. A replay sees a non-PENDING payment.
            refunds.save(Refund.builder().payment(p).amount(p.getAmount())
                    .reason("Thanh toán sau khi hết hạn giữ chỗ")
                    .idempotencyKey("timeout-" + p.getTxnRef()).build());
            return;
        }
        appointment.setStatus(AppointmentStatus.CONFIRMED); appointment.setHoldExpiresAt(null);
        slots.findByIdForUpdate(appointment.getSlot().getId()).ifPresent(slot -> slot.setStatus(TimeSlotStatus.BOOKED));
    }

    public String browserReturn(String txnRef, String status) {
        // Redirect parameters are informational only; IPN is the source of truth.
        return UriComponentsBuilder.fromUriString(properties.getFrontendUrl())
                .pathSegment("payment", "return")
                .queryParamIfPresent("txnRef", Optional.ofNullable(txnRef))
                .queryParam("status", status)
                .build().encode().toUriString();
    }

    private static String sign(Map<String,String> fields, String secret) {
        String signed = SIGNED_FIELDS.stream().filter(fields::containsKey).map(k -> k + "=" + fields.get(k)).reduce((a,b) -> a + "," + b).orElse("");
        try { javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(signed.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException("Không thể ký yêu cầu SePay", e); }
    }
    private static String appendParam(String url, String key, String value) {
        return UriComponentsBuilder.fromUri(URI.create(url)).replaceQueryParam(key, value).build(true).toUriString();
    }
    @SuppressWarnings("unchecked") private static Map<String,Object> asMap(Object o) { return o instanceof Map<?,?> ? (Map<String,Object>) o : Map.of(); }
    private static BigDecimal decimal(Object o) { try { return new BigDecimal(String.valueOf(o)); } catch (Exception e) { return BigDecimal.valueOf(-1); } }
    private static String string(Object o) { return o == null ? null : String.valueOf(o); }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    private static boolean httpUrl(String value, boolean requireHttps) {
        if (blank(value)) return false;
        try {
            URI uri = URI.create(value);
            return uri.getHost() != null && uri.getUserInfo() == null
                    && ("https".equalsIgnoreCase(uri.getScheme())
                        || (!requireHttps && "http".equalsIgnoreCase(uri.getScheme())));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
    private static boolean constantTimeEquals(String a, String b) { return b != null && java.security.MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8)); }
}
