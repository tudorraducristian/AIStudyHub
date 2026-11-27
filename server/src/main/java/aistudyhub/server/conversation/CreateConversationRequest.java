package aistudyhub.server.conversation;

import jakarta.validation.constraints.Size;

/** Titlul e optional; gol, devine „Conversație din 20.10, 14:30”. */
public record CreateConversationRequest(
        @Size(max = 100, message = "Titlul poate avea cel mult 100 de caractere") String title) {
}
