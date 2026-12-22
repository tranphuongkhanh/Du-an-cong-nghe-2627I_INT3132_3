package org.example.backend.service;

import jakarta.persistence.EntityManager;
import org.example.backend.dto.request.CreateAppointmentRequest;
import org.example.backend.dto.request.RescheduleAppointmentRequest;
import org.example.backend.repository.RefundRepository;
import org.example.backend.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Use a fresh, disposable PostgreSQL database. Concurrent workers commit independent transactions.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:${BOOKING_TEST_PORT}/clinic_booking_test",
        "spring.datasource.username=postgres", "spring.datasource.password=${BOOKING_TEST_PASSWORD}",
        "spring.datasource.hikari.maximum-pool-size=24", "spring.jpa.show-sql=false",
        "app.sepay.ipn-secret-key=local-test-ipn"
})
@EnabledIfEnvironmentVariable(named = "BOOKING_TEST_PORT", matches = "[0-9]{1,5}")
@Sql(scripts = "/ai-demo.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class BookingIntegrationTest {
    @Autowired JdbcTemplate db;
    @Autowired EntityManager entityManager;
    @Autowired AppointmentHoldExpirationService expiration;
    @Autowired RefundRepository refunds;
    @Autowired RefundStateService refundState;
    @Autowired AppointmentService appointments;
    @Autowired AdminDashboardService dashboard;
    @Autowired SepayPaymentService sepay;
    @Autowired TransactionTemplate transactions;
    @MockitoBean RefundAutomationService refundWorker;

    private CreateAppointmentRequest request(long patient, long slot) {
        var request = new CreateAppointmentRequest();
        request.setProfileId(patient);
        request.setServiceId(810001L);
        request.setSlotId(slot);
        return request;
    }

    @Test
    void onlyOneOfTwentyConcurrentPatientsHoldsTheSameSlot() throws Exception {
        int clients = 20;
        db.update("""
                INSERT INTO account(id, email, phone, full_name, password_hash, role)
                OVERRIDING SYSTEM VALUE SELECT i, 'test'||i||'@example.invalid', '097'||i,
                'Patient '||i, 'disabled', 'PATIENT' FROM generate_series(820001,820020) i
                """);
        db.update("""
                INSERT INTO patient_profile(id, account_id, relationship, full_name, dob, gender)
                OVERRIDING SYSTEM VALUE SELECT id, id, 'SELF', full_name, '1990-01-01', 'OTHER'
                FROM account WHERE id BETWEEN 820001 AND 820020
                """);
        var pool = Executors.newFixedThreadPool(clients);
        var barrier = new CyclicBarrier(clients);
        var connections = ConcurrentHashMap.<Integer>newKeySet();
        var results = new ArrayList<Future<Boolean>>();
        try {
            for (long id = 820001; id <= 820020; id++) {
                long patient = id;
                results.add(pool.submit(() -> {
                    try {
                        return transactions.execute(tx -> {
                            connections.add(db.queryForObject("select pg_backend_pid()", Integer.class));
                            try {
                                barrier.await(30, TimeUnit.SECONDS);
                            } catch (Exception error) {
                                throw new AssertionError(error);
                            }
                            appointments.create(patient, request(patient, 810003L));
                            return true;
                        });
                    } catch (ConflictException occupied) {
                        return false;
                    }
                }));
            }
            int successes = 0;
            for (var result : results) if (result.get(45, TimeUnit.SECONDS)) successes++;
            assertEquals(clients, connections.size());
            assertEquals(1, successes);
            assertEquals(1, db.queryForObject(
                    "SELECT count(*) FROM appointment WHERE slot_id=810003 AND status='PENDING'", Integer.class));
            assertEquals("HELD", db.queryForObject("SELECT status FROM time_slot WHERE id=810003", String.class));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @Transactional
    void separateDeadlinesFollowCurrentConfiguration() {
        var original = appointments.create(810001L, request(810001L, 810004L));
        // A subsequent request must read the new policy outside the original persistence context.
        entityManager.flush();
        entityManager.clear();
        db.update("UPDATE system_config SET config_value='4' WHERE config_key='cancel_deadline_hours'");
        db.update("UPDATE system_config SET config_value='1' WHERE config_key='reschedule_deadline_hours'");
        var current = appointments.listMine(810001L, null, null, null, null).stream()
                .filter(item -> item.getId().equals(original.getId())).findFirst().orElseThrow();
        assertEquals(original.getId(), current.getId());
        assertEquals(current.getStartTime().minus(Duration.ofHours(4)), current.getCancelUntil());
        assertEquals(current.getStartTime().minus(Duration.ofHours(1)), current.getRescheduleUntil());
    }

    @Test
    @Transactional
    void expiredHoldCannotBeManuallyCancelledBeforeCleanup() {
        long id = appointments.create(810001L, request(810001L, 810008L)).getId();
        entityManager.flush();
        entityManager.clear();
        db.update("UPDATE appointment SET hold_expires_at=now()-interval '1 second' WHERE id=?", id);
        assertThrows(ConflictException.class, () -> appointments.cancel(810001L, id, null));
    }

    @Test
    @Transactional
    void cancellationAndReschedulingUseIndependentCutoffs() {
        db.update("UPDATE system_config SET config_value='8760' WHERE config_key='cancel_deadline_hours'");
        db.update("UPDATE system_config SET config_value='0' WHERE config_key='reschedule_deadline_hours'");
        var visit = appointments.create(810001L, request(810001L, 810009L));
        var change = new RescheduleAppointmentRequest();
        change.setSlotId(visit.getSlotId());
        assertEquals(visit.getStartTime(), appointments.reschedule(810001L, visit.getId(), change).getRescheduleUntil());
        assertThrows(ConflictException.class, () -> appointments.cancel(810001L, visit.getId(), null));
    }

    @Test
    @Transactional
    void totalsIncludeOriginalReceiptsAndOnlyDeductCompletedRefundsInTheirOwnPeriod() {
        long appointment = appointments.create(810001L, request(810001L, 810005L)).getId();
        db.update("""
                INSERT INTO payment(appointment_id, amount, method, gateway, status, txn_ref, paid_at)
                SELECT ?, 100000, 'ONLINE', 'SEPAY', s, s, '2026-01-31 22:00:00+07'
                FROM unnest(ARRAY['REFUNDED','PARTIAL_REFUNDED','PAID','FAILED','PENDING']) AS s
                """, appointment);
        db.update("""
                INSERT INTO refund(payment_id,amount,status,refunded_at)
                SELECT id, CASE status WHEN 'REFUNDED' THEN 100000 ELSE 50000 END,
                    CASE status WHEN 'PAID' THEN 'PROCESSING' ELSE 'COMPLETED' END,
                    '2026-02-01 01:00:00+07' FROM payment WHERE appointment_id=?
                AND status IN ('REFUNDED','PARTIAL_REFUNDED','PAID')
                """, appointment);
        LocalDate day = LocalDate.of(2026, 1, 31);
        assertEquals(300000, dashboard.get(day, day).getRevenue().getNet().intValueExact());
        assertEquals(-150000, dashboard.get(day.plusDays(1), day.plusDays(1)).getRevenue().getNet().intValueExact());
        assertEquals(150000, dashboard.get(day, day.plusDays(1)).getRevenue().getNet().intValueExact());
    }

    private long expiredPayment(long slot, String invoice) {
        long id = appointments.create(810001L, request(810001L, slot)).getId();
        db.update("UPDATE appointment SET hold_expires_at=now()-interval '1 second' WHERE id=?", id);
        db.update("""
                INSERT INTO payment(appointment_id, amount, method, gateway, status, txn_ref)
                VALUES (?,100000,'ONLINE','SEPAY','PENDING',?)
                """, id, invoice);
        return id;
    }

    private Map<String, Object> captured(String invoice, String transaction) {
        return Map.of("notification_type", "ORDER_PAID",
                "order", Map.of("order_invoice_number", invoice, "order_amount", "100000",
                        "order_currency", "VND", "order_status", "CAPTURED"),
                "transaction", Map.of("transaction_amount", "100000", "transaction_currency", "VND",
                        "transaction_status", "APPROVED", "transaction_id", transaction));
    }

    @Test
    @Transactional
    void lateCaptureAfterRebookingRefundsOnlyTheOriginalPayment() throws Exception {
        long expired = expiredPayment(810007L, "released-slot");
        entityManager.flush();
        entityManager.clear();
        expiration.expireHolds();
        long replacement = appointments.create(810002L, request(810002L, 810007L)).getId();
        var ipn = captured("released-slot", "gateway-2");
        sepay.processIpn(ipn, "local-test-ipn");
        var client = mock(SepayRefundClient.class);
        when(client.submit(eq("gateway-2"), any(), eq("timeout-released-slot")))
                .thenReturn(Map.of("data", Map.of("refund_id", "simulated", "status", "succeeded")));
        var worker = new RefundAutomationService(refunds, client, refundState);
        worker.processDueRefunds();
        sepay.processIpn(ipn, "local-test-ipn");
        worker.processDueRefunds();
        entityManager.flush();
        verify(client).submit(eq("gateway-2"), argThat(amount -> amount.compareTo(BigDecimal.valueOf(100000)) == 0),
                eq("timeout-released-slot"));
        assertEquals("REFUNDED", db.queryForObject("SELECT status FROM payment WHERE appointment_id=?", String.class, expired));
        assertEquals("PENDING", db.queryForObject("SELECT status FROM appointment WHERE id=?", String.class, replacement));
        assertEquals("HELD", db.queryForObject("SELECT status FROM time_slot WHERE id=810007", String.class));
    }

    @Test
    void repeatedLateCaptureCommitsOneFullRefundWithoutRebooking() {
        long id = expiredPayment(810006L, "late-capture");
        var ipn = captured("late-capture", "gateway-1");
        sepay.processIpn(ipn, "local-test-ipn");
        sepay.processIpn(ipn, "local-test-ipn");
        assertEquals("CANCELLED", db.queryForObject("SELECT status FROM appointment WHERE id=?", String.class, id));
        assertEquals("AVAILABLE", db.queryForObject("SELECT status FROM time_slot WHERE id=810006", String.class));
        assertEquals(1, db.queryForObject("""
                SELECT count(*) FROM refund r JOIN payment p ON r.payment_id=p.id
                WHERE p.appointment_id=? AND p.status='PAID' AND r.status='REQUESTED'
                  AND r.amount=p.amount AND p.gateway_txn_no='gateway-1'
                """, Integer.class, id));
    }
}
