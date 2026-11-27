package aistudyhub.server.notification;

import aistudyhub.server.Fixtures;
import aistudyhub.server.user.UserRepository;
import aistudyhub.server.websocket.SocketRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    NotificationRepository repo = mock(NotificationRepository.class);
    UserRepository users = mock(UserRepository.class);
    SocketRegistry registry = mock(SocketRegistry.class);
    NotificationService service = new NotificationService(repo, users, registry, JsonMapper.builder().build(), clock);

    @Test void savedTypeIsStoredAndSentWithItsId() {
        when(users.getReferenceById(5L)).thenReturn(Fixtures.user(5L));
        when(repo.save(any())).thenAnswer(i -> {
            Notification n = i.getArgument(0);
            n.setId(41L);
            return n;
        });

        service.notify(5L, NotificationType.QUIZ_READY, "Quiz-ul „Q” e gata.", Map.of("quizId", 7L));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().isRead()).isFalse();
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 10, 0));

        String json = sentJson(5L);
        assertThat(json).contains("\"type\":\"QUIZ_READY\"", "\"notificationId\":41", "\"quizId\":7");
    }

    @Test void chatReplyIsSentButNotStored() {
        service.notify(5L, NotificationType.CHAT_REPLY, "Răspuns nou", Map.of("conversationId", 3L));

        verify(repo, never()).save(any());
        assertThat(sentJson(5L)).contains("\"type\":\"CHAT_REPLY\"", "\"notificationId\":null");
    }

    private String sentJson(Long userId) {
        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(registry).send(eq(userId), json.capture());
        return json.getValue();
    }
}
