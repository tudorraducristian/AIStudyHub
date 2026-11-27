package aistudyhub.server.notification;

import java.time.LocalDateTime;

public record NotificationDto(Long id, NotificationType type, String message, boolean read, LocalDateTime createdAt) {
    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getMessage(), n.isRead(), n.getCreatedAt());
    }
}
