package org.example.backend.repository;

import org.example.backend.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    Optional<Attachment> findByIdAndUploadedById(Long id, Long accountId);
    java.util.List<Attachment> findAllByMedicalRecordIdOrderByUploadedAtAsc(Long recordId);
    Optional<Attachment> findByIdAndMedicalRecordPatientProfileAccountId(Long id, Long accountId);
}
