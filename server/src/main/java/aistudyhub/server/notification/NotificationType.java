package aistudyhub.server.notification;

/**
 * Tipurile de eveniment trimise pe WebSocket. Doar cele care merita clopotelul se salveaza (D28):
 * raspunsul din chat sta deja in chat_messages.
 */
public enum NotificationType {
    DOCUMENT_READY(true),
    DOCUMENT_FAILED(true),
    SUMMARY_READY(true),
    SUMMARY_FAILED(true),
    QUIZ_READY(true),
    QUIZ_FAILED(true),
    ATTEMPT_GRADED(true),
    CHAT_REPLY(false),
    CHAT_FAILED(false);

    private final boolean saved;

    NotificationType(boolean saved) {
        this.saved = saved;
    }

    public boolean isSaved() {
        return saved;
    }
}
