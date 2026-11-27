package aistudyhub.server.websocket;

import aistudyhub.server.auth.AuthInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** Linia telefonica deschisa: o tine minte la conectare si o uita la inchidere. Vorbeste doar serverul. */
@Component
public class NotificationSocketHandler extends TextWebSocketHandler {
    /** Cat poate astepta o trimitere (ms) si cati octeti pot sta la coada, inainte ca sesiunea sa fie inchisa. */
    private static final int SEND_TIME_LIMIT_MS = 5000;
    private static final int BUFFER_SIZE_LIMIT = 65536;

    private final SocketRegistry socketRegistry;

    public NotificationSocketHandler(SocketRegistry socketRegistry) {
        this.socketRegistry = socketRegistry;
    }

    /**
     * Cele 2 fire din fundal pot trimite deodata pe aceeasi conexiune, iar o sesiune WebSocket nu suporta asta.
     * Decoratorul pune trimiterile la rand.
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        socketRegistry.add(userId(session),
                new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        socketRegistry.remove(userId(session), session.getId());
    }

    /** Ce trimite clientul se ignora: directia e doar server -> client. */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
    }

    private static Long userId(WebSocketSession session) {
        return (Long) session.getAttributes().get(AuthInterceptor.USER_ID);
    }
}
