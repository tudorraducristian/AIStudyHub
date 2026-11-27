package aistudyhub.server.attempt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record SubmitAttemptRequest(LocalDateTime startedAt,
                                   @NotNull(message = "Lipsesc răspunsurile") List<@Valid AnswerRequest> answers) {
}
