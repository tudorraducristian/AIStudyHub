package aistudyhub.server.conversation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AskRequest(
        @NotBlank(message = "Scrie o întrebare")
        @Size(max = 2000, message = "Întrebarea poate avea cel mult 2000 de caractere")
        String content) {
}
