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
}

