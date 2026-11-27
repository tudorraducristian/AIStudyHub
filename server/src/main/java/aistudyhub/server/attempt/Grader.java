package aistudyhub.server.attempt;

import aistudyhub.server.common.ApiException;
import aistudyhub.server.quiz.Question;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Profesorul cu baremul: logica pura, fara baza si fara Spring, deci se testeaza cu obiecte simple.
 * Verifica raspunsurile in ordinea: intrebare straina, dublura, varianta invalida, raspuns lipsa.
 */
@Component
public class Grader {
    private static final Set<String> OPTIONS = Set.of("A", "B", "C", "D");

    public Grader() {
    }

    public GradedAttempt grade(List<Question> questions, List<AnswerRequest> answers, LocalDateTime now) {
        Map<Long, Question> byId = new HashMap<>();
        questions.forEach(q -> byId.put(q.getId(), q));

        for (AnswerRequest answer : answers) {
            if (!byId.containsKey(answer.questionId())) {
                throw ApiException.badRequest("Întrebarea " + answer.questionId() + " nu e în quiz");
            }
        }
        Map<Long, AnswerRequest> answerById = new HashMap<>();
        for (AnswerRequest answer : answers) {
            if (answerById.put(answer.questionId(), answer) != null) {
                throw ApiException.badRequest("Întrebarea " + answer.questionId() + " are două răspunsuri");
            }
        }
        for (AnswerRequest answer : answers) {
            if (!OPTIONS.contains(normalize(answer.chosenOption()))) {
                throw ApiException.badRequest("Varianta trebuie să fie A, B, C sau D");
            }
        }
        if (!answerById.keySet().equals(new HashSet<>(byId.keySet()))) {
            throw ApiException.badRequest("Răspunde la toate întrebările");
        }

        List<GradedAnswer> graded = new ArrayList<>();
        int score = 0;
        for (Question question : questions) {
            AnswerRequest answer = answerById.get(question.getId());
            String chosen = normalize(answer.chosenOption());
            boolean correct = chosen.equals(question.getCorrectOption());
            if (correct) {
                score++;
            }
            graded.add(new GradedAnswer(question, chosen, correct, notInFuture(answer.answeredAt(), now)));
        }
        return new GradedAttempt(score, questions.size(), graded);
    }

    private static String normalize(String option) {
        return option == null ? "" : option.strip().toUpperCase(Locale.ROOT);
    }

    /** Ora de pe telefon poate lipsi sau poate fi in viitor, daca ceasul lui o ia inainte. */
    private static LocalDateTime notInFuture(LocalDateTime time, LocalDateTime now) {
        return time == null || time.isAfter(now) ? now : time;
    }
}
