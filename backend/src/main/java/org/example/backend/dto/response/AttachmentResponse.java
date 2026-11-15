package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.Attachment;
import java.time.Instant;

@Getter @Builder
public class AttachmentResponse {
    private Long id, recordId, fileSize;
    private String fileName, fileType;
    private Instant uploadedAt;
    public static AttachmentResponse from(Attachment a) {
        return AttachmentResponse.builder().id(a.getId()).recordId(a.getMedicalRecord().getId()).fileName(a.getFileName()).fileType(a.getFileType()).fileSize(a.getFileSize()).uploadedAt(a.getUploadedAt()).build();
    }
}
