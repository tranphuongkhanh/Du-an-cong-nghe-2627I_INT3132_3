package org.example.backend.repository;

import org.example.backend.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    boolean existsByPatientProfileId(Long patientProfileId);
    boolean existsByAppointmentId(Long appointmentId);
    boolean existsByPrescriptionCode(String prescriptionCode);
    java.util.Optional<MedicalRecord> findByAppointmentId(Long appointmentId);
    java.util.Optional<MedicalRecord> findByIdAndDoctorAccountId(Long id, Long accountId);
    java.util.List<MedicalRecord> findAllByPatientProfileAccountIdAndPatientProfileIdOrderByCreatedAtDesc(Long accountId, Long profileId);
    java.util.List<MedicalRecord> findAllByPatientProfileAccountIdOrderByCreatedAtDesc(Long accountId);
    java.util.Optional<MedicalRecord> findByIdAndPatientProfileAccountId(Long id, Long accountId);
    java.util.List<MedicalRecord> findAllByPatientProfileIdOrderByCreatedAtDesc(Long profileId);
}

