package aistudyhub.server.websocket;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Forma unui mesaj trimis pe WebSocket, de exemplu:
 * {"type":"QUIZ_READY","notificationId":41,"message":"...","data":{"quizId":7},"createdAt":"2026-11-05T14:32:10"}.
 * La CHAT_REPLY si CHAT_FAILED, notificationId e null: ele nu se salveaza.
 */
public record SocketEvent(String type, Long notificationId, String message, Map<String, Object> data,
                          LocalDateTime createdAt) {
}
