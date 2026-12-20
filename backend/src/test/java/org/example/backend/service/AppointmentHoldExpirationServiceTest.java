package org.example.backend.service;

import org.example.backend.entity.Appointment;
import org.example.backend.entity.TimeSlot;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.PaymentRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AppointmentHoldExpirationServiceTest {
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final TimeSlotRepository slots = mock(TimeSlotRepository.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final AppointmentHoldExpirationService service = new AppointmentHoldExpirationService(
            appointments, payments, slots, new TimeSlotAvailability(slots), new TransactionTemplate(transactionManager));

    @Test
    void cancelsExpiredHoldAndReleasesSlotInOneTransaction() {
        var slot = TimeSlot.builder().id(2L).status(TimeSlotStatus.HELD).build();
        var appointment = Appointment.builder().id(1L).slot(slot).status(AppointmentStatus.PENDING)
                .holdExpiresAt(Instant.now().minusSeconds(60)).build();
        var transaction = new SimpleTransactionStatus();
        when(transactionManager.getTransaction(any())).thenReturn(transaction);
        when(appointments.findExpiredHoldIds(eq(AppointmentStatus.PENDING), any())).thenReturn(List.of(1L));
        when(appointments.findByIdForUpdate(1L)).thenReturn(Optional.of(appointment));
        when(slots.findByIdForUpdate(2L)).thenReturn(Optional.of(slot));

        service.expireHolds();

        assertEquals(AppointmentStatus.CANCELLED, appointment.getStatus());
        assertEquals(Appointment.PAYMENT_TIMEOUT, appointment.getCancelReason());
        assertNotNull(appointment.getCancelledAt());
        assertNull(appointment.getHoldExpiresAt());
        assertEquals(TimeSlotStatus.AVAILABLE, slot.getStatus());
        verify(transactionManager).commit(transaction);
    }

    @Test
    void rechecksStatusDeadlineAndPaymentAfterLockingTheAppointment() {
        var confirmed = Appointment.builder().status(AppointmentStatus.CONFIRMED).build();
        var extended = Appointment.builder().status(AppointmentStatus.PENDING)
                .holdExpiresAt(Instant.now().plusSeconds(600)).build();
        var paid = Appointment.builder().status(AppointmentStatus.PENDING)
                .holdExpiresAt(Instant.now().minusSeconds(60)).build();
        when(transactionManager.getTransaction(any())).thenAnswer(invocation -> new SimpleTransactionStatus());
        when(appointments.findExpiredHoldIds(eq(AppointmentStatus.PENDING), any())).thenReturn(List.of(1L, 2L, 3L));
        when(appointments.findByIdForUpdate(1L)).thenReturn(Optional.of(confirmed));
        when(appointments.findByIdForUpdate(2L)).thenReturn(Optional.of(extended));
        when(appointments.findByIdForUpdate(3L)).thenReturn(Optional.of(paid));
        when(payments.existsByAppointmentIdAndStatus(3L, PaymentStatus.PAID)).thenReturn(true);

        service.expireHolds();

        assertEquals(AppointmentStatus.CONFIRMED, confirmed.getStatus());
        assertEquals(AppointmentStatus.PENDING, extended.getStatus());
        assertEquals(AppointmentStatus.PENDING, paid.getStatus());
        verifyNoInteractions(slots);
    }
}
