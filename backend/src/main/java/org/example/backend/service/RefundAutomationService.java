package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.entity.Refund;
import org.example.backend.enums.RefundStatus;
import org.example.backend.repository.RefundRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RefundAutomationService {
    private final RefundRepository refunds;
    private final SepayRefundClient sepay;
    private final RefundStateService state;

    @Scheduled(fixedDelayString = "${app.sepay.refund-poll-ms:30000}")
    public void processDueRefunds() {
        refunds.findTop50ByStatusOrderByRequestedAtAsc(RefundStatus.REQUESTED).forEach(this::submit);
        refunds.findTop50ByStatusOrderByRequestedAtAsc(RefundStatus.PROCESSING).forEach(this::reconcile);
    }

    private void submit(Refund candidate) {
        RefundStateService.Prepared prepared = state.prepare(candidate.getId());
        if (prepared == null) return;
        try {
            Map<String,Object> response = sepay.submit(prepared.transactionId(), prepared.amount(), prepared.idempotencyKey());
            Map<String,Object> data = asMap(response.get("data"));
            state.recordSubmission(prepared.id(), text(data.get("refund_id")), text(data.get("status")), response);
        } catch (SepayRefundClient.FinalSepayException e) {
            state.fail(prepared.id(), e.getMessage(), e.getResponse());
        } catch (Exception ignored) {
            // Retry with the persisted idempotency key on the next scheduled run.
        }
    }

    private void reconcile(Refund candidate) {
        RefundStateService.Reconciliation data = state.reconciliation(candidate.getId());
        if (data == null || data.refundId() == null) return;
        try {
            Map<String,Object> response = sepay.getRefund(data.refundId());
            state.updateStatus(data.id(), text(asMap(response.get("data")).get("status")), response);
        } catch (SepayRefundClient.FinalSepayException e) {
            state.fail(data.id(), e.getMessage(), e.getResponse());
        } catch (Exception ignored) {
            // Retry status reconciliation on the next scheduled run.
        }
    }

    private static Map<String,Object> asMap(Object value) {
        if (value instanceof Map<?,?> map) {
            @SuppressWarnings("unchecked") Map<String,Object> cast = (Map<String,Object>) map;
            return cast;
        }
        return Map.of();
    }
    private static String text(Object value) { return value == null ? null : String.valueOf(value); }
}
