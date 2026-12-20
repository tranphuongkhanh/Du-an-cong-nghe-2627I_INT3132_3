package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.backend.config.AppProperties;
import org.example.backend.dto.response.AttachmentResponse;
import org.example.backend.entity.Attachment;
import org.example.backend.exception.BadRequestException;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.AttachmentRepository;
import org.example.backend.repository.MedicalRecordRepository;
import org.example.backend.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

@Service @RequiredArgsConstructor
@Slf4j
public class MedicalAttachmentService {
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED = Set.of("application/pdf", "image/jpeg", "image/png");
    private final AttachmentRepository attachments;
    private final MedicalRecordRepository records;
    private final AccountRepository accounts;
    private final AppProperties properties;
    private final S3Client s3;

    @Transactional
    public AttachmentResponse upload(Long accountId, Long recordId, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Vui lòng chọn tệp cần tải lên");
        if (file.getSize() > MAX_SIZE) throw new BadRequestException("Dung lượng tệp tối đa là 10 MB");
        String type = file.getContentType();
        if (type == null || !ALLOWED.contains(type.toLowerCase())) throw new BadRequestException("Chỉ chấp nhận PDF, JPG hoặc PNG");
        var record = records.findByIdAndDoctorAccountId(recordId, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh án được phân công"));
        String originalName = Paths.get(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename()).getFileName().toString();
        String storedName = UUID.randomUUID().toString();
        String bucket = properties.getMinio().getBucket();
        try {
            try { s3.headBucket(HeadBucketRequest.builder().bucket(bucket).build()); }
            catch (software.amazon.awssdk.services.s3.model.S3Exception e) {
                if (e.statusCode() != 404) throw e;
                s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            }
            try (var stream = file.getInputStream()) {
                s3.putObject(PutObjectRequest.builder().bucket(bucket).key(storedName).contentType(type.toLowerCase()).build(),
                        RequestBody.fromInputStream(stream, file.getSize()));
            }
        } catch (IOException | RuntimeException e) {
            log.error("Failed to store attachment for medical record {}", recordId, e);
            throw new BadRequestException("Không thể lưu tệp lên MinIO. Vui lòng kiểm tra kết nối và cấu hình lưu trữ.");
        }
        try {
            Attachment attachment = Attachment.builder().medicalRecord(record).fileName(originalName).fileUrl(storedName).fileType(type.toLowerCase()).fileSize(file.getSize()).uploadedBy(accounts.getReferenceById(accountId)).build();
            return AttachmentResponse.from(attachments.saveAndFlush(attachment));
        } catch (RuntimeException e) {
            try { s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(storedName).build()); } catch (RuntimeException ignored) { }
            throw e;
        }
    }

    @Transactional
    public void delete(Long accountId, Long attachmentId) {
        Attachment a = attachments.findByIdAndUploadedById(attachmentId, accountId).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tệp do bạn tải lên"));
        try { s3.deleteObject(DeleteObjectRequest.builder().bucket(properties.getMinio().getBucket()).key(a.getFileUrl()).build()); }
        catch (RuntimeException e) { throw new BadRequestException("Không thể xóa tệp khỏi MinIO"); }
        attachments.delete(a);
    }
}
