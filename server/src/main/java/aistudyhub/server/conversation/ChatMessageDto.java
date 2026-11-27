package aistudyhub.server.conversation;

import aistudyhub.server.ai.ChatRole;

import java.time.LocalDateTime;

public record ChatMessageDto(Long id, ChatRole role, String content, LocalDateTime createdAt) {
    public static ChatMessageDto from(ChatMessage m) {
        return new ChatMessageDto(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt());
    }
}
