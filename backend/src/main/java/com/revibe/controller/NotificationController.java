package com.revibe.controller;

import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.NotificationDtos.NotificationResponse;
import com.revibe.dto.NotificationDtos.UnreadCount;
import com.revibe.security.UserPrincipal;
import com.revibe.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Every endpoint works only on the logged-in user's own notifications. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @AuthenticationPrincipal UserPrincipal me) {
        return notificationService.list(me, page, size);
    }

    /** Small and cheap, the navbar bell calls this every 30 seconds. */
    @GetMapping("/unread-count")
    public UnreadCount unreadCount(@AuthenticationPrincipal UserPrincipal me) {
        return new UnreadCount(notificationService.unreadCount(me));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> readAll(@AuthenticationPrincipal UserPrincipal me) {
        notificationService.markAllRead(me);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> read(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me) {
        notificationService.markRead(id, me);
        return ResponseEntity.noContent().build();
    }
}
