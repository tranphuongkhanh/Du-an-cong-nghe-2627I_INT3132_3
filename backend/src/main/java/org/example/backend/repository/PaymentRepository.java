package org.example.backend.repository;

import org.example.backend.entity.Payment;
import org.example.backend.enums.PaymentMethod;
import org.example.backend.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByAppointmentIdAndStatus(Long appointmentId, PaymentStatus status);
    boolean existsByAppointmentIdAndStatus(Long appointmentId, PaymentStatus status);
    Optional<Payment> findFirstByAppointmentIdAndMethodAndStatusOrderByIdAsc(
            Long appointmentId, PaymentMethod method, PaymentStatus status);
    Optional<Payment> findByIdAndAppointmentPatientProfileAccountId(Long id, Long accountId);
    List<Payment> findByAppointmentPatientProfileAccountIdOrderByCreatedAtDesc(Long accountId);
    Optional<Payment> findByTxnRef(String txnRef);

    @Query("SELECT p.appointment.id FROM Payment p WHERE p.txnRef = :txnRef")
    Optional<Long> findAppointmentIdByTxnRef(@Param("txnRef") String txnRef);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.txnRef = :txnRef")
    Optional<Payment> findByTxnRefForUpdate(@Param("txnRef") String txnRef);
}
