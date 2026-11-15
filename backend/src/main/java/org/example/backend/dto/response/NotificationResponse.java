package org.example.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import org.example.backend.entity.Notification;
import org.example.backend.enums.NotificationType;
import java.time.Instant;

@Getter
@Builder
public class NotificationResponse {
    private Long id, appointmentId;
    private NotificationType type;
    private String title, content;
    private boolean read;
    private Instant createdAt, sentAt, readAt;

    public static NotificationResponse from(Notification n) {
        Long appointmentId = n.getAppointment() == null
                ? null
                : n.getAppointment().getId();
        boolean isRead = n.getReadAt() != null
                || n.getStatus() == org.example.backend.enums.NotificationStatus.READ;

        return NotificationResponse.builder()
                .id(n.getId())
                .appointmentId(appointmentId)
                .type(n.getType())
                .title(n.getTitle())
                .content(n.getContent())
                .read(isRead)
                .createdAt(n.getCreatedAt())
                .sentAt(n.getSentAt())
                .readAt(n.getReadAt())
                .build();
    }
}
