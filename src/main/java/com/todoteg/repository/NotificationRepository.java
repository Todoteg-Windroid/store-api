package com.todoteg.repository;

import com.todoteg.model.Notification;
import com.todoteg.model.NotificationType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Paginación por cursor: el ID (secuencial) define el orden cronológico,
    // inmune a corrimientos cuando llegan notificaciones nuevas por SSE
    List<Notification> findByRecipientIdOrderByIdDesc(Long recipientId, Pageable pageable);

    List<Notification> findByRecipientIdAndIdLessThanOrderByIdDesc(Long recipientId, Long cursor, Pageable pageable);

    long countByRecipientIdAndReadFalse(Long recipientId);

    boolean existsByRecipientIdAndTypeAndRelatedVariantIdAndCreatedAtAfter(
            Long recipientId, NotificationType type, Long relatedVariantId, LocalDateTime after);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.recipient.id = :recipientId AND n.read = false")
    void markAllAsReadByRecipientId(Long recipientId);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.read = true AND n.createdAt < :cutoff")
    int deleteReadOlderThan(LocalDateTime cutoff);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.read = false AND n.createdAt < :cutoff")
    int deleteUnreadOlderThan(LocalDateTime cutoff);
}
