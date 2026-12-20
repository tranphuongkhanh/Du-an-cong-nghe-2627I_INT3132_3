package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.response.AttachmentResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.entity.MedicalRecord;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import java.util.List;

@Service @RequiredArgsConstructor
public class PatientMedicalService {
    private final MedicalRecordRepository records;
    private final PrescriptionItemRepository prescriptions;
    private final AttachmentRepository attachments;
    private final AppProperties properties;
    private final S3Client s3;

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> list(Long accountId, Long profileId) {
        var list = profileId == null ? records.findAllByPatientProfileAccountIdOrderByCreatedAtDesc(accountId)
                : records.findAllByPatientProfileAccountIdAndPatientProfileIdOrderByCreatedAtDesc(accountId, profileId);
        return list.stream().map(r -> response(r)).toList();
    }
    @Transactional(readOnly = true)
    public MedicalRecordResponse get(Long accountId, Long id) {
        return response(records.findByIdAndPatientProfileAccountId(id, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh án")));
    }
    @Transactional(readOnly = true)
    public Download downloadAttachment(Long accountId, Long id) {
        var a = attachments.findByIdAndMedicalRecordPatientProfileAccountId(id, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tệp"));
        var result = s3.getObjectAsBytes(GetObjectRequest.builder().bucket(properties.getMinio().getBucket()).key(a.getFileUrl()).build());
        return new Download(a.getFileName(), a.getFileType(), result.asByteArray());
    }
    @Transactional(readOnly = true)
    public byte[] prescriptionPdf(Long accountId, Long id) {
        MedicalRecord r = records.findByIdAndPatientProfileAccountId(id, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh án"));
        return PrescriptionPdf.render(r, prescriptions.findAllByMedicalRecordId(id), properties.getClinic());
    }
    private MedicalRecordResponse response(MedicalRecord r) {
        var files = attachments.findAllByMedicalRecordIdOrderByUploadedAtAsc(r.getId()).stream().map(AttachmentResponse::from).toList();
        return MedicalRecordResponse.from(r, prescriptions.findAllByMedicalRecordId(r.getId()), files);
    }
    public record Download(String fileName, String contentType, byte[] data) { }
}
