package org.example.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.example.backend.entity.Refund;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.RefundStatus;
import org.example.backend.repository.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RefundStateService {
    private final RefundRepository refunds;
    private final ObjectMapper mapper;

    @Transactional
    public Prepared prepare(Long id) {
        Refund r = refunds.findByIdForUpdate(id).orElse(null);
        if (r == null || r.getStatus() != RefundStatus.REQUESTED) return null;
        if (r.getPayment().getGatewayTxnNo() == null || r.getPayment().getGatewayTxnNo().isBlank()) {
            r.setStatus(RefundStatus.FAILED);
            r.setReason("SePay chưa cung cấp mã giao dịch để hoàn tiền");
            return null;
        }
        if (r.getIdempotencyKey() == null) r.setIdempotencyKey("refund-" + r.getPayment().getTxnRef() + "-" + r.getId());
        return new Prepared(r.getId(), r.getPayment().getGatewayTxnNo(), r.getAmount(), r.getIdempotencyKey());
    }

    @Transactional
    public void recordSubmission(Long id, String refundId, String status, Map<String,Object> response) {
        Refund r = refunds.findByIdForUpdate(id).orElse(null);
        if (r == null || r.getStatus() != RefundStatus.REQUESTED) return;
        r.setGatewayRefundRef(refundId);
        saveResponse(r, response);
        update(r, status);
    }

    @Transactional
    public void updateStatus(Long id, String status, Map<String,Object> response) {
        Refund r = refunds.findByIdForUpdate(id).orElse(null);
        if (r == null || r.getStatus() != RefundStatus.PROCESSING) return;
        saveResponse(r, response);
        update(r, status);
    }

    @Transactional
    public void fail(Long id, String reason, Map<String,Object> response) {
        Refund r = refunds.findByIdForUpdate(id).orElse(null);
        if (r == null || (r.getStatus() != RefundStatus.REQUESTED && r.getStatus() != RefundStatus.PROCESSING)) return;
        r.setStatus(RefundStatus.FAILED);
        r.setReason(reason == null ? "SePay từ chối yêu cầu hoàn tiền" : reason.substring(0, Math.min(reason.length(), 255)));
        if (response != null) saveResponse(r, response);
    }

    @Transactional(readOnly = true)
    public Reconciliation reconciliation(Long id) {
        Refund r = refunds.findById(id).orElse(null);
        return r == null ? null : new Reconciliation(r.getId(), r.getGatewayRefundRef());
    }

    private void update(Refund r, String providerStatus) {
        if ("succeeded".equalsIgnoreCase(providerStatus)) {
            r.setStatus(RefundStatus.COMPLETED);
            r.setRefundedAt(Instant.now());
            r.getPayment().setStatus(r.getAmount().compareTo(r.getPayment().getAmount()) >= 0
                    ? PaymentStatus.REFUNDED : PaymentStatus.PARTIAL_REFUNDED);
        } else if ("failed".equalsIgnoreCase(providerStatus) || "rejected".equalsIgnoreCase(providerStatus)) {
            r.setStatus(RefundStatus.FAILED);
        } else {
            r.setStatus(RefundStatus.PROCESSING);
        }
    }

    private void saveResponse(Refund r, Map<String,Object> response) {
        try { r.setGatewayResponse(mapper.writeValueAsString(response)); }
        catch (Exception e) { throw new IllegalStateException("Không thể lưu phản hồi hoàn tiền SePay", e); }
    }

    public record Prepared(Long id, String transactionId, BigDecimal amount, String idempotencyKey) {}
    public record Reconciliation(Long id, String refundId) {}
}
