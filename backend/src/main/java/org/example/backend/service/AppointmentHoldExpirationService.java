package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.entity.Appointment;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.TimeSlotStatus;
import org.example.backend.repository.AppointmentRepository;
import org.example.backend.repository.PaymentRepository;
import org.example.backend.repository.TimeSlotRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentHoldExpirationService {
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final TimeSlotRepository slots;
    private final TimeSlotAvailability slotAvailability;
    private final TransactionTemplate transactions;

    @Scheduled(fixedDelayString = "${app.appointments.hold-expiration-poll-ms:60000}")
    public void expireHolds() {
        Instant cutoff = Instant.now();
        for (Long appointmentId : appointments.findExpiredHoldIds(AppointmentStatus.PENDING, cutoff)) {
            try {
                transactions.executeWithoutResult(transaction -> expireHold(appointmentId, cutoff));
            } catch (RuntimeException exception) {
                log.warn("Could not release expired hold for appointment {}; retrying on the next run", appointmentId, exception);
            }
        }
    }

    private void expireHold(Long appointmentId, Instant cutoff) {
        var appointment = appointments.findByIdForUpdate(appointmentId).orElse(null);
        if (appointment == null || !appointment.isHoldExpired(cutoff)
                || payments.existsByAppointmentIdAndStatus(appointmentId, PaymentStatus.PAID)) {
            return;
        }

        expireLocked(appointment, cutoff);
    }

    // Both the scheduler and the payment callback already hold the appointment lock.
    void expireLocked(Appointment appointment, Instant cutoff) {
        if (!appointment.isHoldExpired(cutoff)) return;
        var slot = slots.findByIdForUpdate(appointment.getSlot().getId()).orElseThrow();
        if (slot.getStatus() == TimeSlotStatus.HELD) {
            slotAvailability.release(slot);
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(cutoff);
        appointment.setCancelReason(Appointment.PAYMENT_TIMEOUT);
        appointment.setHoldExpiresAt(null);
    }
}
