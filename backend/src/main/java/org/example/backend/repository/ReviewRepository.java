package org.example.backend.repository;

import org.example.backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    long countByDoctorId(Long doctorId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.doctor.id = :doctorId")
    Double averageRating(@Param("doctorId") Long doctorId);

    @Query("SELECT r.appointment.id FROM Review r WHERE r.appointment.patientProfile.account.id = :accountId")
    java.util.Set<Long> findReviewedAppointmentIds(@Param("accountId") Long accountId);

    @Query(value = "SELECT r FROM Review r JOIN FETCH r.appointment a LEFT JOIN FETCH a.patientProfile WHERE r.doctor.id = :doctorId",
           countQuery = "SELECT COUNT(r) FROM Review r WHERE r.doctor.id = :doctorId")
    Page<Review> findByDoctorIdWithDetails(@Param("doctorId") Long doctorId, Pageable pageable);
}

