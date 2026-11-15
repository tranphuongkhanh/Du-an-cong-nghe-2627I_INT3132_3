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

    @Query(value = "SELECT r FROM Review r JOIN FETCH r.appointment a LEFT JOIN FETCH a.patientProfile WHERE r.doctor.id = :doctorId",
           countQuery = "SELECT COUNT(r) FROM Review r WHERE r.doctor.id = :doctorId")
    Page<Review> findByDoctorIdWithDetails(@Param("doctorId") Long doctorId, Pageable pageable);
}

