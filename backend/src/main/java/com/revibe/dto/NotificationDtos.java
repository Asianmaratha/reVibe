package com.revibe.dto;

import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(Long id, String type, String title, String message, String link,
                                       boolean read, LocalDateTime createdAt) {
    }

    public record UnreadCount(long count) {
    }
}
