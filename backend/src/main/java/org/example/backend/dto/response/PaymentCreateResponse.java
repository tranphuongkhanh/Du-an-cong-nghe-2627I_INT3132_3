package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Getter @Builder
public class PaymentCreateResponse {
    private Long paymentId;
    private Long appointmentId;
    private BigDecimal amount;
    private String paymentUrl;
    private Map<String, String> checkoutFields;
    private Instant expiresAt;
}
