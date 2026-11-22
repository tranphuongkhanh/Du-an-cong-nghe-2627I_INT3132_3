package org.example.backend.repository;

import org.example.backend.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.example.backend.enums.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    @Query(value = "SELECT r FROM Refund r JOIN FETCH r.payment p JOIN FETCH p.appointment a JOIN FETCH a.patientProfile profile JOIN FETCH a.doctor d JOIN FETCH d.account JOIN FETCH a.service JOIN FETCH a.slot WHERE (:status IS NULL OR r.status = :status) ORDER BY r.requestedAt DESC, r.id DESC",
            countQuery = "SELECT COUNT(r) FROM Refund r WHERE (:status IS NULL OR r.status = :status)")
    Page<Refund> findForAdmin(@Param("status") RefundStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Refund r JOIN FETCH r.payment p JOIN FETCH p.appointment WHERE r.id = :id")
    Optional<Refund> findByIdForUpdate(@Param("id") Long id);

    List<Refund> findTop50ByStatusOrderByRequestedAtAsc(org.example.backend.enums.RefundStatus status);
}
