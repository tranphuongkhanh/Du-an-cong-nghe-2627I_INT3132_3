package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.AttachmentResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.dto.response.PatientProfileResponse;
import org.example.backend.entity.AuditLog;
import org.example.backend.enums.AuditAction;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorPatientService {
    private final AppointmentRepository appointments;
    private final PatientProfileRepository profiles;
    private final MedicalRecordRepository records;
    private final PrescriptionItemRepository prescriptions;
    private final AttachmentRepository attachments;
    private final AuditLogRepository auditLogs;

    @Transactional
    public PatientProfileResponse getProfile(Long doctorAccountId, Long profileId) {
        ensureDoctorHasAppointment(doctorAccountId, profileId);
        var profile = profiles.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân"));
        auditLogs.save(AuditLog.builder()
                .accountId(doctorAccountId)
                .action(AuditAction.VIEW)
                .entity("PATIENT_PROFILE")
                .entityId(profileId)
                .patientProfileId(profileId)
                .build());
        return PatientProfileResponse.fromEntity(profile);
    }

    @Transactional
    public List<MedicalRecordResponse> medicalRecords(Long doctorAccountId, Long profileId) {
        ensureDoctorHasAppointment(doctorAccountId, profileId);
        return records.findAllByPatientProfileIdOrderByCreatedAtDesc(profileId).stream()
                .map(record -> {
                    auditLogs.save(AuditLog.builder()
                            .accountId(doctorAccountId)
                            .action(AuditAction.VIEW)
                            .entity("MEDICAL_RECORD")
                            .entityId(record.getId())
                            .patientProfileId(profileId)
                            .build());
                    var fileResponses = attachments.findAllByMedicalRecordIdOrderByUploadedAtAsc(record.getId())
                            .stream().map(AttachmentResponse::from).toList();
                    return MedicalRecordResponse.from(record,
                            prescriptions.findAllByMedicalRecordId(record.getId()), fileResponses);
                })
                .toList();
    }

    private void ensureDoctorHasAppointment(Long doctorAccountId, Long profileId) {
        if (!appointments.existsByPatientProfileIdAndDoctorAccountId(profileId, doctorAccountId)) {
            throw new ResourceNotFoundException("Không tìm thấy hồ sơ bệnh nhân được phân công cho bác sĩ");
        }
    }
}
