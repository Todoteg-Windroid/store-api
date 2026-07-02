package com.todoteg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.todoteg.dto.NotificationDTO;
import com.todoteg.dto.NotificationPageDTO;
import com.todoteg.model.*;
import com.todoteg.repository.NotificationRepository;
import com.todoteg.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userRepository;

    @Value("${notifications.low-stock-threshold:5}")
    private int lowStockThreshold;

    @Value("${notifications.retention-days-read:30}")
    private int retentionDaysRead;

    @Value("${notifications.retention-days-unread:90}")
    private int retentionDaysUnread;

    private final ConcurrentHashMap<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    // ── SSE connection management ──────────────────────────────

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.put(userId, emitter);
        log.info("[NOTIF] SSE subscribed userId={} totalConnected={}", userId, emitters.size());

        emitter.onCompletion(() -> { emitters.remove(userId, emitter); log.info("[NOTIF] SSE disconnected userId={}", userId); });
        emitter.onTimeout(() -> { emitters.remove(userId, emitter); log.info("[NOTIF] SSE timeout userId={}", userId); });
        emitter.onError(e -> { emitters.remove(userId, emitter); log.warn("[NOTIF] SSE error userId={}: {}", userId, e.getMessage()); });

        try {
            emitter.send(SseEmitter.event().name("connected").data("OK"));
        } catch (IOException e) {
            emitters.remove(userId, emitter);
        }

        return emitter;
    }

    @Scheduled(fixedRate = 25000)
    public void heartbeat() {
        emitters.forEach((userId, emitter) -> {
            try {
                emitter.send(SseEmitter.event().name("heartbeat").data("ping"));
            } catch (Exception e) {
                emitters.remove(userId, emitter);
            }
        });
    }

    // ── Retention cleanup ──────────────────────────────────────

    // Las no leídas conservan valor informativo, por eso su retención es mayor
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeOldNotifications() {
        int read = notificationRepository
                .deleteReadOlderThan(LocalDateTime.now().minusDays(retentionDaysRead));
        int unread = notificationRepository
                .deleteUnreadOlderThan(LocalDateTime.now().minusDays(retentionDaysUnread));
        if (read + unread > 0) {
            log.info("[NOTIF] Retención: eliminadas {} leídas (>{}d) y {} no leídas (>{}d)",
                    read, retentionDaysRead, unread, retentionDaysUnread);
        }
    }

    // ── Business notification triggers ─────────────────────────

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyOrderCreated(Long orderId, String customerName, Double amount) {
        try {
            String title = "Nueva orden recibida";
            String message = String.format("Orden #%d de %s por COP %.0f", orderId, customerName, amount);

            List<UserProfile> admins = userRepository.findAllByIsSuperuserTrue();
            log.info("[NOTIF] notifyOrderCreated — orderId={} admins={}", orderId, admins.size());
            for (UserProfile admin : admins) {
                Notification notification = persist(admin, "ADMIN", NotificationType.ORDER_CREATED,
                        title, message, "ORDER", orderId);
                log.info("[NOTIF] Saved notification id={} for admin userId={}", notification.getId(), admin.getId());
                push(admin.getId(), notification);
            }
        } catch (Exception e) {
            log.error("[NOTIF] Error notificando orden creada: {}", e.getMessage(), e);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyOrderStatusChanged(Long orderId, Long customerId, OrderStatus newStatus) {
        try {
            UserProfile customer = userRepository.findById(customerId)
                    .orElseThrow(() -> new RuntimeException("User not found: " + customerId));

            log.info("[NOTIF] notifyOrderStatusChanged — orderId={} customerId={} status={}", orderId, customerId, newStatus);
            String title = "Estado de tu orden actualizado";
            String message = String.format("Tu orden #%d ahora está: %s", orderId, newStatus.getDescription());

            Notification notification = persist(customer, "USER", NotificationType.ORDER_STATUS_CHANGED,
                    title, message, "ORDER", orderId);
            log.info("[NOTIF] Saved notification id={} for customer userId={} emitterPresent={}", notification.getId(), customer.getId(), emitters.containsKey(customer.getId()));
            push(customer.getId(), notification);
        } catch (Exception e) {
            log.error("[NOTIF] Error notificando cambio de estado de orden: {}", e.getMessage(), e);
        }
    }

    /**
     * @param productId    ID of the product that owns the variant (navigation target)
     * @param variantId    ID of the variant whose stock changed
     * @param productTitle Product title (read from outer transaction before calling)
     * @param variantDesc  Options description (read from outer transaction before calling)
     * @param stock        Current stock after deduction
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void checkAndNotifyStock(Long productId, Long variantId, String productTitle, String variantDesc, int stock) {
        try {
            if (stock > lowStockThreshold) return;

            NotificationType type = stock == 0 ? NotificationType.OUT_OF_STOCK : NotificationType.LOW_STOCK;
            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);

            String title = stock == 0 ? "Sin stock" : "Stock bajo";
            String message = stock == 0
                    ? String.format("%s – %s: sin unidades disponibles", productTitle, variantDesc)
                    : String.format("%s – %s: solo %d unidades restantes", productTitle, variantDesc, stock);

            // findAllByIsSuperuserTrue() loads managed entities in this new transaction
            List<UserProfile> admins = userRepository.findAllByIsSuperuserTrue();
            for (UserProfile admin : admins) {
                boolean alreadyNotified = notificationRepository
                        .existsByRecipientIdAndTypeAndRelatedVariantIdAndCreatedAtAfter(
                                admin.getId(), type, variantId, oneHourAgo);
                if (alreadyNotified) continue;

                Notification notification = persist(admin, "ADMIN", type,
                        title, message, "PRODUCT", productId);
                notification.setRelatedVariantId(variantId);
                push(admin.getId(), notification);
            }
        } catch (Exception e) {
            log.error("Error verificando stock para notificaciones: {}", e.getMessage());
        }
    }

    // ── REST operations ────────────────────────────────────────

    public NotificationPageDTO getNotifications(Long userId, Long cursor, int size) {
        // Se pide size + 1 para detectar si quedan más antiguas sin una query de count
        PageRequest limit = PageRequest.of(0, size + 1);
        List<Notification> rows = (cursor == null)
                ? notificationRepository.findByRecipientIdOrderByIdDesc(userId, limit)
                : notificationRepository.findByRecipientIdAndIdLessThanOrderByIdDesc(userId, cursor, limit);

        boolean hasMore = rows.size() > size;
        List<NotificationDTO> items = rows.stream()
                .limit(size)
                .map(this::toDTO)
                .toList();

        return NotificationPageDTO.builder()
                .items(items)
                .nextCursor(hasMore ? items.get(items.size() - 1).getId() : null)
                .hasMore(hasMore)
                .build();
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getRecipient().getId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsReadByRecipientId(userId);
    }

    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getRecipient().getId().equals(userId)) {
                notificationRepository.delete(n);
            }
        });
    }

    // ── Helpers ────────────────────────────────────────────────

    private Notification persist(UserProfile recipient, String scope,
                                  NotificationType type, String title,
                                  String message, String entityType, Long entityId) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setRecipientScope(scope);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRelatedEntityType(entityType);
        n.setRelatedEntityId(entityId);
        return notificationRepository.save(n);
    }

    private void push(Long userId, Notification notification) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter == null) {
            log.info("[NOTIF] push skipped — no SSE emitter for userId={}", userId);
            return;
        }
        try {
            emitter.send(SseEmitter.event()
                    .name("notification")
                    .data(objectMapper.writeValueAsString(toDTO(notification))));
            log.info("[NOTIF] push OK — userId={} notifId={}", userId, notification.getId());
        } catch (Exception e) {
            log.warn("[NOTIF] push failed — userId={}: {}", userId, e.getMessage());
            emitters.remove(userId, emitter);
        }
    }

    public NotificationDTO toDTO(Notification n) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId(n.getId());
        dto.setRecipientScope(n.getRecipientScope());
        dto.setType(n.getType().name());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setRelatedEntityType(n.getRelatedEntityType());
        dto.setRelatedEntityId(n.getRelatedEntityId());
        dto.setRelatedVariantId(n.getRelatedVariantId());
        dto.setRead(n.isRead());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }
}
