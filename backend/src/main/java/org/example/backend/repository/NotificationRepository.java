package org.example.backend.repository;

import org.example.backend.entity.Notification;
import org.example.backend.enums.NotificationChannel;
import org.example.backend.enums.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByAppointmentIdAndTypeAndChannel(Long appointmentId,
            org.example.backend.enums.NotificationType type, NotificationChannel channel);
    Page<Notification> findAllByAccountIdAndChannelAndStatusInOrderByCreatedAtDesc(
            Long accountId,
            NotificationChannel channel,
            java.util.Collection<NotificationStatus> statuses,
            Pageable pageable);

    Page<Notification> findAllByAccountIdAndChannelAndStatusInAndReadAtIsNullOrderByCreatedAtDesc(
            Long accountId,
            NotificationChannel channel,
            java.util.Collection<NotificationStatus> statuses,
            Pageable pageable);

    long countByAccountIdAndChannelAndStatusAndReadAtIsNull(
            Long accountId,
            NotificationChannel channel,
            NotificationStatus status);

    Optional<Notification> findByIdAndAccountIdAndChannel(
            Long id,
            Long accountId,
            NotificationChannel channel);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("""
            UPDATE Notification n
            SET n.status = org.example.backend.enums.NotificationStatus.READ,
                n.readAt = CURRENT_TIMESTAMP
            WHERE n.account.id = :accountId
              AND n.channel = org.example.backend.enums.NotificationChannel.IN_APP
              AND n.status = org.example.backend.enums.NotificationStatus.SENT
              AND n.readAt IS NULL
            """)
    int markAllAsRead(
            @org.springframework.data.repository.query.Param("accountId") Long accountId);
}
