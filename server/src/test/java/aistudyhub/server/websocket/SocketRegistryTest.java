package aistudyhub.server.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SocketRegistryTest {
    SocketRegistry registry = new SocketRegistry();
    WebSocketSession s1 = session("s1");
    WebSocketSession s2 = session("s2");

    @Test void bothSessionsOfAUserReceive() throws IOException {
        registry.add(5L, s1);
        registry.add(5L, s2);
        registry.send(5L, "{}");
        verify(s1).sendMessage(new TextMessage("{}"));
        verify(s2).sendMessage(new TextMessage("{}"));
    }

    @Test void otherUsersDoNotReceive() throws IOException {
        registry.add(5L, s1);
        registry.send(6L, "{}");
        verify(s1, never()).sendMessage(any());
    }

    @Test void failingSessionIsDroppedAndOthersStillReceive() throws IOException {
        doThrow(new IOException("conexiune moarta")).when(s1).sendMessage(any());
        registry.add(5L, s1);
        registry.add(5L, s2);

        registry.send(5L, "{}");

        verify(s2).sendMessage(new TextMessage("{}"));
        assertThat(registry.count(5L)).isEqualTo(1);
    }

    @Test void removedSessionNoLongerReceives() throws IOException {
        registry.add(5L, s1);
        registry.remove(5L, "s1");
        registry.send(5L, "{}");
        assertThat(registry.count(5L)).isZero();
        verify(s1, never()).sendMessage(any());
    }

    @Test void sendingToUserWithoutSessionsDoesNothing() {
        assertThatCode(() -> registry.send(9L, "{}")).doesNotThrowAnyException();
    }

    private static WebSocketSession session(String id) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        return session;
    }
}
