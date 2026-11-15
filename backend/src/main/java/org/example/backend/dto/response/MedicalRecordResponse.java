package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.MedicalRecord;
import org.example.backend.entity.PrescriptionItem;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter @Builder
public class MedicalRecordResponse {
    private Long id, appointmentId, patientProfileId, doctorId;
    private String patientName, symptoms, diagnosis, advice;
    private LocalDate followUpDate;
    private Instant createdAt, updatedAt;
    private List<Prescription> prescriptions;
    private List<AttachmentResponse> attachments;
    @Getter @Builder public static class Prescription {
        private String drugName, dosage, duration, instruction;
        public static Prescription from(PrescriptionItem item) { return Prescription.builder().drugName(item.getDrugName()).dosage(item.getDosage()).duration(item.getDuration()).instruction(item.getInstruction()).build(); }
    }
    public static MedicalRecordResponse from(MedicalRecord r, List<PrescriptionItem> items) {
        return from(r, items, List.of());
    }
    public static MedicalRecordResponse from(MedicalRecord r, List<PrescriptionItem> items, List<AttachmentResponse> attachments) {
        return MedicalRecordResponse.builder().id(r.getId()).appointmentId(r.getAppointment().getId()).patientProfileId(r.getPatientProfile().getId()).doctorId(r.getDoctor().getId()).patientName(r.getPatientProfile().getFullName()).symptoms(r.getSymptoms()).diagnosis(r.getDiagnosis()).advice(r.getAdvice()).followUpDate(r.getFollowUpDate()).createdAt(r.getCreatedAt()).updatedAt(r.getUpdatedAt()).prescriptions(items.stream().map(Prescription::from).toList()).attachments(attachments).build();
    }
}
