package org.example.backend.repository;

import org.example.backend.entity.PatientProfile;
import org.example.backend.enums.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {

    Optional<PatientProfile> findByAccountIdAndRelationship(Long accountId, RelationshipType relationship);

    List<PatientProfile> findAllByAccountId(Long accountId);

    List<PatientProfile> findAllByAccountIdOrderByIdAsc(Long accountId);

    Optional<PatientProfile> findByIdAndAccountId(Long id, Long accountId);

    boolean existsByAccountIdAndRelationship(Long accountId, RelationshipType relationship);

    @org.springframework.data.jpa.repository.Query("""
            SELECT p FROM PatientProfile p
            WHERE (:keyword IS NULL OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR p.phone LIKE CONCAT('%', :keyword, '%')
                   OR CAST(p.id AS string) = :keyword)
            ORDER BY p.fullName ASC
            """)
    List<PatientProfile> searchProfiles(@org.springframework.data.repository.query.Param("keyword") String keyword);
}

