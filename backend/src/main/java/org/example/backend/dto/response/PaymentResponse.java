package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.Payment;
import org.example.backend.enums.PaymentMethod;
import org.example.backend.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Builder
public class PaymentResponse {
    private Long id;
    private Long appointmentId;
    private BigDecimal amount;
    private PaymentMethod method;
    private String gateway;
    private PaymentStatus status;
    private String txnRef;
    private String paymentUrl;
    private Instant paidAt;
    private Instant createdAt;

    public static PaymentResponse fromEntity(Payment p) {
        return PaymentResponse.builder().id(p.getId()).appointmentId(p.getAppointment().getId())
                .amount(p.getAmount()).method(p.getMethod()).gateway(p.getGateway()).status(p.getStatus())
                .txnRef(p.getTxnRef()).paidAt(p.getPaidAt()).createdAt(p.getCreatedAt()).build();
    }
}
