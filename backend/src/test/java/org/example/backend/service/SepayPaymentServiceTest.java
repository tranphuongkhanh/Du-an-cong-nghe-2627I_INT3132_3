package org.example.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.backend.config.AppProperties;
import org.example.backend.entity.Appointment;
import org.example.backend.entity.Payment;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentMethod;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.PaymentRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SepayPaymentServiceTest {
    private final AppProperties properties = new AppProperties();
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final SepayPaymentService service = new SepayPaymentService(
            properties, appointments, payments, mock(TimeSlotRepository.class), new ObjectMapper());
    private final Appointment appointment = Appointment.builder().id(1L).status(AppointmentStatus.PENDING)
            .fee(new BigDecimal("200000.00")).holdExpiresAt(Instant.now().plusSeconds(600)).build();

    @BeforeEach
    void configureCheckout() {
        var config = properties.getSepay();
        config.setMerchantId("merchant-test");
        config.setSecretKey("test-key");
        config.setIpnSecretKey("test-ipn-key");
        config.setSuccessUrl("https://clinic.example/payment/return?status=success");
        config.setErrorUrl("https://clinic.example/payment/return?status=failed");
        config.setCancelUrl("https://clinic.example/payment/return?status=cancelled");
        when(appointments.findOwnedByIdForUpdate(1L, 2L)).thenReturn(Optional.of(appointment));
    }

    @Test
    void createsPendingPaymentAndReturnsBrowserCheckoutForm() {
        when(payments.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(3L);
            return payment;
        });

        var result = service.create(2L, 1L);

        assertEquals(3L, result.getPaymentId());
        assertEquals(properties.getSepay().getCheckoutUrl(), result.getPaymentUrl());
        assertEquals("200000", result.getCheckoutFields().get("order_amount"));
        assertTrue(result.getCheckoutFields().get("order_invoice_number").startsWith("APT1P"));
        assertTrue(result.getCheckoutFields().containsKey("signature"));
        assertFalse(result.getCheckoutFields().containsValue("test-key"));
        assertFalse(result.getCheckoutFields().containsValue("test-ipn-key"));
    }

    @Test
    void signsAndReusesPendingPaymentOnRetry() {
        var payment = Payment.builder().id(3L).appointment(appointment).gateway("SEPAY")
                .method(PaymentMethod.ONLINE).status(PaymentStatus.PENDING)
                .txnRef("APT1PTEST").amount(appointment.getFee()).build();
        when(payments.findFirstByAppointmentIdAndMethodAndStatusOrderByIdAsc(1L, PaymentMethod.ONLINE, PaymentStatus.PENDING))
                .thenReturn(Optional.of(payment));

        var result = service.create(2L, 1L);

        assertEquals(3L, result.getPaymentId());
        assertEquals("APT1PTEST", result.getCheckoutFields().get("order_invoice_number"));
        assertEquals("a1bbr4nxP4yZXyAQ9yDDEhmwBqkJfP0cYegkdweXWdc=", result.getCheckoutFields().get("signature"));
        verify(payments, never()).save(any());
    }

    @Test
    void holdsCheckoutWhenPaymentConfirmationIsUnconfigured() {
        properties.getSepay().setIpnSecretKey("");

        var error = assertThrows(ResponseStatusException.class, () -> service.create(2L, 1L));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verify(payments, never()).save(any());
    }

    @Test
    void sendsBrowserReturnsToFrontendEvenWhenCallbackIsOnBackend() {
        properties.setFrontendUrl("https://clinic.example");
        properties.getSepay().setSuccessUrl("https://api.clinic.example/payments/callback/sepay/success");

        assertEquals("https://clinic.example/payment/return?txnRef=APT1PTEST&status=success",
                service.browserReturn("APT1PTEST", "success"));
    }
}
