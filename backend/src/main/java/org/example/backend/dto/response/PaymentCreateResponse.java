package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Builder
public class PaymentCreateResponse {
    private Long paymentId;
    private Long appointmentId;
    private BigDecimal amount;
    private String paymentUrl;
    private Instant expiresAt;
}
