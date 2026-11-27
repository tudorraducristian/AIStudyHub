package aistudyhub.server.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Harta conexiunilor deschise: userId -> (id-ul sesiunii -> sesiunea).
 * Un utilizator poate avea mai multe: web-ul si telefonul, sau doua tab-uri.
 */
@Component
public class SocketRegistry {
    private static final Logger log = LoggerFactory.getLogger(SocketRegistry.class);

    private final Map<Long, Map<String, WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public SocketRegistry() {
    }

    public void add(Long userId, WebSocketSession session) {
        sessions.computeIfAbsent(userId, id -> new ConcurrentHashMap<>()).put(session.getId(), session);
    }

    public void remove(Long userId, String sessionId) {
        sessions.computeIfPresent(userId, (id, userSessions) -> {
            userSessions.remove(sessionId);
            return userSessions.isEmpty() ? null : userSessions;
        });
    }

    /** Trimite pe toate conexiunile utilizatorului. O conexiune moarta iese din harta; celelalte primesc mai departe. */
    public void send(Long userId, String json) {
        Map<String, WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null) {
            return;
        }
        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : userSessions.values()) {
            try {
                session.sendMessage(message);
            } catch (IOException | IllegalStateException e) {
                log.info("Conexiunea {} a utilizatorului {} nu mai raspunde; iese din harta", session.getId(), userId);
                remove(userId, session.getId());
            }
        }
    }

    public int count(Long userId) {
        Map<String, WebSocketSession> userSessions = sessions.get(userId);
        return userSessions == null ? 0 : userSessions.size();
    }
}
