package org.example.backend.repository;

import org.example.backend.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d WHERE d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.id = :id")
    Optional<Doctor> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.account.id = :accountId")
    Optional<Doctor> findByAccountIdWithDetails(@Param("accountId") Long accountId);

    boolean existsByAccountId(Long accountId);

    @Query(value = "SELECT d FROM Doctor d JOIN FETCH d.account a JOIN FETCH d.specialty s " +
            "WHERE (:specialtyId IS NULL OR s.id = :specialtyId) " +
            "AND (:active IS NULL OR d.active = :active) " +
            "AND LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) ",
            countQuery = "SELECT COUNT(d) FROM Doctor d JOIN d.account a JOIN d.specialty s " +
                    "WHERE (:specialtyId IS NULL OR s.id = :specialtyId) " +
                    "AND (:active IS NULL OR d.active = :active) " +
                    "AND LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) ")
    org.springframework.data.domain.Page<Doctor> searchAdminDoctors(
            @Param("specialtyId") Long specialtyId,
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            org.springframework.data.domain.Pageable pageable
    );

    @Query(value = "SELECT d FROM Doctor d JOIN FETCH d.account a JOIN FETCH d.specialty s " +
            "WHERE d.active = true " +
            "AND (:specialtyId IS NULL OR s.id = :specialtyId) " +
            "AND (:keyword IS NULL OR LOWER(a.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))",
            countQuery = "SELECT COUNT(d) FROM Doctor d " +
                    "WHERE d.active = true " +
                    "AND (:specialtyId IS NULL OR d.specialty.id = :specialtyId) " +
                    "AND (:keyword IS NULL OR LOWER(d.account.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    org.springframework.data.domain.Page<Doctor> searchPublicDoctors(
            @Param("specialtyId") Long specialtyId,
            @Param("keyword") String keyword,
            org.springframework.data.domain.Pageable pageable
    );

    @Query(value = "SELECT d FROM Doctor d JOIN FETCH d.account a JOIN FETCH d.specialty s " +
            "WHERE d.active = true AND (:specialtyId IS NULL OR s.id = :specialtyId)",
            countQuery = "SELECT COUNT(d) FROM Doctor d " +
                    "WHERE d.active = true AND (:specialtyId IS NULL OR d.specialty.id = :specialtyId)")
    org.springframework.data.domain.Page<Doctor> searchPublicDoctorsWithoutKeyword(
            @Param("specialtyId") Long specialtyId,
            org.springframework.data.domain.Pageable pageable
    );
}

