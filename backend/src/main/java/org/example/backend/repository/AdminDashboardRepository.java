package org.example.backend.repository;

import org.example.backend.entity.Appointment;
import org.example.backend.enums.AppointmentStatus;
import org.example.backend.enums.PaymentStatus;
import org.example.backend.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface AdminDashboardRepository extends JpaRepository<Appointment, Long> {
    @Query("SELECT a.status, COUNT(a) FROM Appointment a WHERE a.slot.startTime >= :from AND a.slot.startTime < :to GROUP BY a.status")
    List<Object[]> countAppointmentsByStatus(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT a.doctor.specialty.id, a.doctor.specialty.name, COUNT(a) FROM Appointment a WHERE a.slot.startTime >= :from AND a.slot.startTime < :to GROUP BY a.doctor.specialty.id, a.doctor.specialty.name ORDER BY COUNT(a) DESC")
    List<Object[]> countAppointmentsBySpecialty(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.slot.startTime >= :from AND a.slot.startTime < :to")
    long countAppointments(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.status = :status AND a.slot.startTime >= :from AND a.slot.startTime < :to")
    long countAppointmentsByStatus(@Param("status") AppointmentStatus status, @Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status IN :statuses AND p.paidAt >= :from AND p.paidAt < :to")
    java.math.BigDecimal sumPaid(@Param("statuses") List<PaymentStatus> statuses, @Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM Refund r WHERE r.status = :status AND r.refundedAt >= :from AND r.refundedAt < :to")
    java.math.BigDecimal sumRefunded(@Param("status") RefundStatus status, @Param("from") Instant from, @Param("to") Instant to);
}
