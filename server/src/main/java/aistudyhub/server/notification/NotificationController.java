package aistudyhub.server.notification;

import aistudyhub.server.auth.AuthInterceptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CRUD 17-18: clopotelul. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                      @RequestParam(required = false) Boolean unread) {
        return notificationService.list(userId, unread);
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        notificationService.markRead(userId, id);
    }
}
