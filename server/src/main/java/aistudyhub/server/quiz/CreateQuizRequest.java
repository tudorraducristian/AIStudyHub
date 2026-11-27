package aistudyhub.server.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Ambele campuri sunt optionale: questionCount lipsa devine 5 (D16), titlul gol devine „Quiz: <document>”. */
public record CreateQuizRequest(
        @Min(value = 3, message = "Quiz-ul are între 3 și 10 întrebări")
        @Max(value = 10, message = "Quiz-ul are între 3 și 10 întrebări")
        Integer questionCount,
        @Size(max = 200, message = "Titlul poate avea cel mult 200 de caractere")
        String title) {

    public static final int DEFAULT_QUESTIONS = 5;

    public int questionCountOrDefault() {
        return questionCount == null ? DEFAULT_QUESTIONS : questionCount;
    }
}
