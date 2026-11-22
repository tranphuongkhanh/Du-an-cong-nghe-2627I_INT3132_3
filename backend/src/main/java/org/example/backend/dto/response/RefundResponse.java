package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.Refund;
import org.example.backend.enums.RefundStatus;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Builder
public class RefundResponse {
    private Long id;
    private Long paymentId;
    private Long appointmentId;
    private String patientName;
    private String gateway;
    private String paymentMethod;
    private BigDecimal paymentAmount;
    private BigDecimal refundAmount;
    private String reason;
    private RefundStatus status;
    private Long processedBy;
    private String gatewayRefundRef;
    private Instant requestedAt;
    private Instant refundedAt;

    public static RefundResponse fromEntity(Refund r) {
        var payment = r.getPayment();
        var appointment = payment.getAppointment();
        return RefundResponse.builder().id(r.getId()).paymentId(payment.getId()).appointmentId(appointment.getId())
                .patientName(appointment.getPatientProfile().getFullName()).gateway(payment.getGateway())
                .paymentMethod(payment.getMethod().name()).paymentAmount(payment.getAmount()).refundAmount(r.getAmount())
                .reason(r.getReason()).status(r.getStatus()).processedBy(r.getProcessedBy() == null ? null : r.getProcessedBy().getId())
                .gatewayRefundRef(r.getGatewayRefundRef()).requestedAt(r.getRequestedAt()).refundedAt(r.getRefundedAt()).build();
    }
}
