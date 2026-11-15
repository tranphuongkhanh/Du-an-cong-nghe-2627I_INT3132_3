package org.example.backend.repository;

import org.example.backend.entity.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {
    List<PrescriptionItem> findAllByMedicalRecordId(Long recordId);
    void deleteAllByMedicalRecordId(Long recordId);
}
