package com.revibe.service;

import com.revibe.dto.CommonDtos.PageResponse;
import com.revibe.dto.NotificationDtos.NotificationResponse;
import com.revibe.entity.Notification;
import com.revibe.enums.NotificationType;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.repository.NotificationRepository;
import com.revibe.repository.UserRepository;
import com.revibe.security.UserPrincipal;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and reads in-app notifications. {@link #send} joins the caller's transaction, so a notification is saved
 * together with the order change that caused it (both succeed or both are rolled back).
 */
@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void send(Long userId, NotificationType type, String title, String message, String link) {
        Notification n = new Notification();
        n.setUser(userRepository.getReferenceById(userId));
        n.setType(type);
        n.setTitle(truncate(title, 150));
        n.setMessage(truncate(message, 500));
        n.setLink(link);
        notificationRepository.save(n);
    }

    public PageResponse<NotificationResponse> list(UserPrincipal me, int page, int size) {
        var result = notificationRepository.findForUser(me.getId(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PageResponse.from(result, NotificationService::toResponse);
    }

    public long unreadCount(UserPrincipal me) {
        return notificationRepository.countUnread(me.getId());
    }

    /** Only your own notifications can be found, so other users' ids give a normal 404. */
    @Transactional
    public void markRead(Long id, UserPrincipal me) {
        Notification n = notificationRepository.findByIdForUser(id, me.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (n.getReadAt() == null) {
            n.setReadAt(LocalDateTime.now());
        }
    }

    @Transactional
    public void markAllRead(UserPrincipal me) {
        notificationRepository.markAllRead(me.getId(), LocalDateTime.now());
    }

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType().name(), n.getTitle(), n.getMessage(), n.getLink(),
                n.getReadAt() != null, n.getCreatedAt());
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "...";
    }
}
