package aistudyhub.server.attempt;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** Un raspuns trimis de client. answeredAt e optional: lipsa sau din viitor, devine ora serverului. */
public record AnswerRequest(@NotNull(message = "Lipsește id-ul întrebării") Long questionId, String chosenOption,
                            LocalDateTime answeredAt) {
}
