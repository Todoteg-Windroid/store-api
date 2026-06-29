package com.todoteg.controller;

import com.todoteg.dto.NotificationDTO;
import com.todoteg.model.UserProfile;
import com.todoteg.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // ── SSE streams ───────────────────────────────────────────

    @GetMapping(value = "/admin/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter adminStream(@AuthenticationPrincipal UserProfile user) {
        return notificationService.subscribe(user.getId());
    }

    @GetMapping(value = "/user/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter userStream(@AuthenticationPrincipal UserProfile user) {
        return notificationService.subscribe(user.getId());
    }

    // ── Admin endpoints ───────────────────────────────────────

    @GetMapping("/admin/notifications")
    public ResponseEntity<Page<NotificationDTO>> getAdminNotifications(
            @AuthenticationPrincipal UserProfile user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                notificationService.getNotifications(user.getId(), PageRequest.of(page, size)));
    }

    @GetMapping("/admin/notifications/unread-count")
    public ResponseEntity<Map<String, Long>> getAdminUnreadCount(@AuthenticationPrincipal UserProfile user) {
        return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount(user.getId())));
    }

    @PatchMapping("/admin/notifications/{id}/read")
    public ResponseEntity<Void> markAdminAsRead(
            @PathVariable Long id, @AuthenticationPrincipal UserProfile user) {
        notificationService.markAsRead(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/admin/notifications/read-all")
    public ResponseEntity<Void> markAllAdminAsRead(@AuthenticationPrincipal UserProfile user) {
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/admin/notifications/{id}")
    public ResponseEntity<Void> deleteAdminNotification(
            @PathVariable Long id, @AuthenticationPrincipal UserProfile user) {
        notificationService.deleteNotification(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    // ── User endpoints ────────────────────────────────────────

    @GetMapping("/user/notifications")
    public ResponseEntity<Page<NotificationDTO>> getUserNotifications(
            @AuthenticationPrincipal UserProfile user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                notificationService.getNotifications(user.getId(), PageRequest.of(page, size)));
    }

    @GetMapping("/user/notifications/unread-count")
    public ResponseEntity<Map<String, Long>> getUserUnreadCount(@AuthenticationPrincipal UserProfile user) {
        return ResponseEntity.ok(Map.of("count", notificationService.getUnreadCount(user.getId())));
    }

    @PatchMapping("/user/notifications/{id}/read")
    public ResponseEntity<Void> markUserAsRead(
            @PathVariable Long id, @AuthenticationPrincipal UserProfile user) {
        notificationService.markAsRead(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/user/notifications/read-all")
    public ResponseEntity<Void> markAllUserAsRead(@AuthenticationPrincipal UserProfile user) {
        notificationService.markAllAsRead(user.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/user/notifications/{id}")
    public ResponseEntity<Void> deleteUserNotification(
            @PathVariable Long id, @AuthenticationPrincipal UserProfile user) {
        notificationService.deleteNotification(id, user.getId());
        return ResponseEntity.noContent().build();
    }
}
