package com.olp.notificationservice.dto;

import com.olp.notificationservice.domain.Notification;
import com.olp.notificationservice.domain.NotificationType;

import java.time.Instant;

public record NotificationResponse(Long id, NotificationType type, String title, String message, Long courseId,
                                   boolean read, Instant createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getCourseId(),
                n.getReadAt() != null, n.getCreatedAt());
    }
}
