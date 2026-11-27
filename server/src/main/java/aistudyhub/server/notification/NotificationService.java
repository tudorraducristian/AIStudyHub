package aistudyhub.server.notification;

import aistudyhub.server.common.ApiException;
import aistudyhub.server.user.UserRepository;
import aistudyhub.server.websocket.SocketEvent;
import aistudyhub.server.websocket.SocketRegistry;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Singurul loc prin care serverul anunta un utilizator: salveaza notificarea, daca e cazul, si o trimite live. */
@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SocketRegistry socketRegistry;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               SocketRegistry socketRegistry, JsonMapper jsonMapper, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.socketRegistry = socketRegistry;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    public void notify(Long userId, NotificationType type, String message, Map<String, Object> data) {
        LocalDateTime now = LocalDateTime.now(clock);
        Long notificationId = null;
        if (type.isSaved()) {
            Notification notification = new Notification();
            notification.setUser(userRepository.getReferenceById(userId));
            notification.setType(type);
            notification.setMessage(message);
            notification.setRead(false);
            notification.setCreatedAt(now);
            notificationId = notificationRepository.save(notification).getId();
        }
        SocketEvent event = new SocketEvent(type.name(), notificationId, message, data, now);
        socketRegistry.send(userId, jsonMapper.writeValueAsString(event));
    }

    /** Ultimele 50 de notificari; cu unread=true, doar cele necitite. */
    public List<NotificationDto> list(Long userId, Boolean unread) {
        List<Notification> notifications = Boolean.TRUE.equals(unread)
                ? notificationRepository.findTop50ByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(userId)
                : notificationRepository.findTop50ByUserIdOrderByCreatedAtDescIdDesc(userId);
        return notifications.stream().map(NotificationDto::from).toList();
    }

    public void markRead(Long userId, Long id) {
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Notificarea nu există"));
        notification.setRead(true);
        notificationRepository.save(notification);
    }
}
