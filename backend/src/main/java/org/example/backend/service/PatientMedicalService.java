package org.example.backend.service;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.response.AttachmentResponse;
import org.example.backend.dto.response.MedicalRecordResponse;
import org.example.backend.entity.MedicalRecord;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import java.io.ByteArrayOutputStream;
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
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(); Document doc = new Document(); PdfWriter.getInstance(doc, out); doc.open();
            doc.add(new Paragraph("DON THUOC")); doc.add(new Paragraph("Benh nhan: " + r.getPatientProfile().getFullName()));
            doc.add(new Paragraph("Bac si: " + r.getDoctor().getAccount().getFullName()));
            doc.add(new Paragraph("Chan doan: " + (r.getDiagnosis() == null ? "" : r.getDiagnosis())));
            for (var p : prescriptions.findAllByMedicalRecordId(id)) doc.add(new Paragraph(p.getDrugName() + " | " + p.getDosage() + " | " + p.getDuration() + " | " + p.getInstruction()));
            if (r.getAdvice() != null) doc.add(new Paragraph("Dan do: " + r.getAdvice())); doc.close(); return out.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Không tạo được PDF đơn thuốc", e); }
    }
    private MedicalRecordResponse response(MedicalRecord r) {
        var files = attachments.findAllByMedicalRecordIdOrderByUploadedAtAsc(r.getId()).stream().map(AttachmentResponse::from).toList();
        return MedicalRecordResponse.from(r, prescriptions.findAllByMedicalRecordId(r.getId()), files);
    }
    public record Download(String fileName, String contentType, byte[] data) { }
}
