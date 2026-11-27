package aistudyhub.server.quiz;

import aistudyhub.server.ai.GeneratedQuestion;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nu ne incredem in ce vine de la AI: un model mic poate trimite 4 intrebari in loc de 5, o varianta goala
 * sau raspunsul „E”. Validatorul verifica tot si intoarce intrebarile curatate: fara spatii la capete,
 * cu varianta corecta ca litera mare.
 */
@Component
public class QuizValidator {
    private static final int MAX_TEXT = 1000;
    private static final int MAX_OPTION = 500;

    public QuizValidator() {
    }

    public List<GeneratedQuestion> validate(List<GeneratedQuestion> questions, int expectedCount) {
        if (questions == null) {
            throw new InvalidQuizException("AI-ul nu a trimis nicio întrebare");
        }
        if (questions.size() != expectedCount) {
            throw new InvalidQuizException("AI-ul a trimis " + questions.size() + " întrebări în loc de " + expectedCount);
        }
        List<GeneratedQuestion> cleaned = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            GeneratedQuestion q = questions.get(i);
            if (q == null) {
                throw new InvalidQuizException("Întrebarea " + (i + 1) + " lipsește");
            }
            int n = i + 1;
            cleaned.add(new GeneratedQuestion(
                    required(q.text(), MAX_TEXT, n, "textul"),
                    required(q.optionA(), MAX_OPTION, n, "varianta A"),
                    required(q.optionB(), MAX_OPTION, n, "varianta B"),
                    required(q.optionC(), MAX_OPTION, n, "varianta C"),
                    required(q.optionD(), MAX_OPTION, n, "varianta D"),
                    correctOption(q.correctOption(), n),
                    required(q.explanation(), MAX_TEXT, n, "explicația")));
        }
        return cleaned;
    }

    private static String required(String value, int maxLength, int number, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidQuizException("Întrebarea " + number + " nu are " + field);
        }
        String stripped = value.strip();
        if (stripped.length() > maxLength) {
            throw new InvalidQuizException("Întrebarea " + number + " are " + field + " prea lung");
        }
        return stripped;
    }

    private static String correctOption(String value, int number) {
        String option = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!List.of("A", "B", "C", "D").contains(option)) {
            throw new InvalidQuizException("Întrebarea " + number + " are răspunsul corect „" + value + "”, nu A-D");
        }
        return option;
    }
}
