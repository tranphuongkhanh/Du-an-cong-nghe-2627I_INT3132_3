package org.example.backend.repository;

import org.example.backend.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.id = :id")
    Optional<Doctor> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.account.id = :accountId")
    Optional<Doctor> findByAccountIdWithDetails(@Param("accountId") Long accountId);

    boolean existsByAccountId(Long accountId);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty ORDER BY d.id DESC")
    List<Doctor> findAllWithDetailsOrderByIdDesc();

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.active = :active ORDER BY d.id DESC")
    List<Doctor> findByActiveWithDetailsOrderByIdDesc(@Param("active") Boolean active);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.specialty.id = :specialtyId ORDER BY d.id DESC")
    List<Doctor> findBySpecialtyIdWithDetailsOrderByIdDesc(@Param("specialtyId") Long specialtyId);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.specialty.id = :specialtyId AND d.active = :active ORDER BY d.id DESC")
    List<Doctor> findBySpecialtyIdAndActiveWithDetailsOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("active") Boolean active);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE " +
            "(LOWER(d.account.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(d.bio) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY d.id DESC")
    List<Doctor> searchByKeywordWithDetailsOrderByIdDesc(@Param("keyword") String keyword);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.active = :active AND " +
            "(LOWER(d.account.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(d.bio) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY d.id DESC")
    List<Doctor> searchByKeywordAndActiveWithDetailsOrderByIdDesc(@Param("keyword") String keyword, @Param("active") Boolean active);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.specialty.id = :specialtyId AND " +
            "(LOWER(d.account.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(d.bio) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY d.id DESC")
    List<Doctor> searchBySpecialtyIdAndKeywordWithDetailsOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("keyword") String keyword);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.account JOIN FETCH d.specialty WHERE d.specialty.id = :specialtyId AND d.active = :active AND " +
            "(LOWER(d.account.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(d.bio) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY d.id DESC")
    List<Doctor> searchBySpecialtyIdAndKeywordAndActiveWithDetailsOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("keyword") String keyword, @Param("active") Boolean active);
}

