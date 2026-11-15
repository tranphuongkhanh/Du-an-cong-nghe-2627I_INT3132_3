package org.example.backend.repository;

import org.example.backend.entity.Payment;
import org.example.backend.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByAppointmentIdAndStatus(Long appointmentId, PaymentStatus status);
    boolean existsByAppointmentIdAndStatus(Long appointmentId, PaymentStatus status);
}
