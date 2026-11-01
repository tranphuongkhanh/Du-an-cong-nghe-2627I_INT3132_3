package org.example.backend.repository;

import org.example.backend.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {

    List<Specialty> findByActiveTrueOrderByNameAsc();

    List<Specialty> findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(String name);

    Optional<Specialty> findByIdAndActiveTrue(Long id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Specialty> findAllByOrderByIdDesc();

    List<Specialty> findByActiveOrderByIdDesc(Boolean active);

    @Query("SELECT s FROM Specialty s WHERE " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Specialty> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT s FROM Specialty s WHERE s.active = :active AND " +
            "(LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY s.id DESC")
    List<Specialty> searchByKeywordAndActive(@Param("keyword") String keyword, @Param("active") Boolean active);
}

