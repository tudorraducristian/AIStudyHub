package aistudyhub.server.attempt;

/** Corectura unei intrebari, dupa predare: acum clientul vede si raspunsul corect, si explicatia (D17). */
public record AnswerResultDto(Long questionId, String text, String chosenOption, String correctOption,
                              boolean correct, String explanation) {
}
