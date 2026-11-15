package org.example.backend.service;

import lombok.RequiredArgsConstructor;
import org.example.backend.dto.response.NotificationResponse;
import org.example.backend.entity.Notification;
import org.example.backend.enums.NotificationChannel;
import org.example.backend.enums.NotificationStatus;
import org.example.backend.exception.ResourceNotFoundException;
import org.example.backend.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private static final List<NotificationStatus> VISIBLE = List.of(NotificationStatus.SENT, NotificationStatus.READ);
    private final NotificationRepository repository;

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(Long accountId, boolean unread, Pageable pageable) {
        Page<Notification> page = unread
                ? repository.findAllByAccountIdAndChannelAndStatusInAndReadAtIsNullOrderByCreatedAtDesc(
                        accountId, NotificationChannel.IN_APP, VISIBLE, pageable)
                : repository.findAllByAccountIdAndChannelAndStatusInOrderByCreatedAtDesc(
                        accountId, NotificationChannel.IN_APP, VISIBLE, pageable);
        return page.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long accountId) {
        return repository.countByAccountIdAndChannelAndStatusAndReadAtIsNull(
                accountId, NotificationChannel.IN_APP, NotificationStatus.SENT);
    }

    @Transactional
    public NotificationResponse markRead(Long accountId, Long id) {
        Notification notification = repository.findByIdAndAccountIdAndChannel(
                        id, accountId, NotificationChannel.IN_APP)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo"));
        if (notification.getStatus() == NotificationStatus.SENT) {
            notification.setStatus(NotificationStatus.READ);
            notification.setReadAt(Instant.now());
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(Long accountId) {
        return repository.markAllAsRead(accountId);
    }
}
