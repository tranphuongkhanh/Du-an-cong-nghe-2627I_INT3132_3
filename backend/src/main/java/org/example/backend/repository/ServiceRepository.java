package org.example.backend.repository;

import org.example.backend.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {

    // Public - active services
    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = true ORDER BY s.name ASC")
    List<Service> findActiveWithSpecialty();

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = true AND s.specialty.id = :specialtyId ORDER BY s.name ASC")
    List<Service> findActiveBySpecialtyId(@Param("specialtyId") Long specialtyId);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = true AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.name ASC")
    List<Service> searchActiveByKeyword(@Param("keyword") String keyword);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = true AND s.specialty.id = :specialtyId AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.name ASC")
    List<Service> searchActiveBySpecialtyIdAndKeyword(@Param("specialtyId") Long specialtyId, @Param("keyword") String keyword);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.id = :id AND s.active = true")
    Optional<Service> findActiveByIdWithSpecialty(@Param("id") Long id);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.id = :id")
    Optional<Service> findByIdWithSpecialty(@Param("id") Long id);

    // Uniqueness checks
    boolean existsByNameIgnoreCaseAndSpecialtyId(String name, Long specialtyId);

    boolean existsByNameIgnoreCaseAndSpecialtyIdAndIdNot(String name, Long specialtyId, Long id);

    // Admin - filtered queries
    @Query("SELECT s FROM Service s JOIN FETCH s.specialty ORDER BY s.id DESC")
    List<Service> findAllWithSpecialtyOrderByIdDesc();

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = :active ORDER BY s.id DESC")
    List<Service> findByActiveWithSpecialtyOrderByIdDesc(@Param("active") Boolean active);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.specialty.id = :specialtyId ORDER BY s.id DESC")
    List<Service> findBySpecialtyIdWithSpecialtyOrderByIdDesc(@Param("specialtyId") Long specialtyId);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.specialty.id = :specialtyId AND s.active = :active ORDER BY s.id DESC")
    List<Service> findBySpecialtyIdAndActiveWithSpecialtyOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("active") Boolean active);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Service> searchByKeywordWithSpecialtyOrderByIdDesc(@Param("keyword") String keyword);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.active = :active AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Service> searchByKeywordAndActiveWithSpecialtyOrderByIdDesc(@Param("keyword") String keyword, @Param("active") Boolean active);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.specialty.id = :specialtyId AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Service> searchBySpecialtyIdAndKeywordWithSpecialtyOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("keyword") String keyword);

    @Query("SELECT s FROM Service s JOIN FETCH s.specialty WHERE s.specialty.id = :specialtyId AND s.active = :active AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Service> searchBySpecialtyIdAndKeywordAndActiveWithSpecialtyOrderByIdDesc(@Param("specialtyId") Long specialtyId, @Param("keyword") String keyword, @Param("active") Boolean active);
}

