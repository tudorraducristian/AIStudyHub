package aistudyhub.server.conversation;

import java.time.LocalDateTime;

public record ConversationDto(Long id, Long documentId, String documentTitle, String title, LocalDateTime createdAt) {
    public static ConversationDto from(Conversation c) {
        return new ConversationDto(c.getId(), c.getDocument().getId(), c.getDocument().getTitle(), c.getTitle(),
                c.getCreatedAt());
    }
}
