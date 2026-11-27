package aistudyhub.server.conversation;

import java.time.LocalDateTime;
import java.util.List;

public record ConversationDetailDto(Long id, Long documentId, String documentTitle, String title,
                                    LocalDateTime createdAt, List<ChatMessageDto> messages) {
}
