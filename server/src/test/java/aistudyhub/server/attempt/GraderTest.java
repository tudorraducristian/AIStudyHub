package aistudyhub.server.attempt;

import aistudyhub.server.Fixtures;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.Quiz;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GraderTest {
    Grader grader = new Grader();
    LocalDateTime now = LocalDateTime.of(2026, 11, 2, 10, 0);
    Quiz quiz = Fixtures.quiz(7L, null, "Quiz", ProcessingStatus.READY);
    List<Question> questions = List.of(
            Fixtures.question(1L, quiz, "A"), Fixtures.question(2L, quiz, "B"), Fixtures.question(3L, quiz, "C"));

    @Test void countsCorrectAnswers() {
        GradedAttempt result = grader.grade(questions, List.of(answer(1, "A"), answer(2, "B"), answer(3, "D")), now);

        assertThat(result.score()).isEqualTo(2);
        assertThat(result.total()).isEqualTo(3);
        assertThat(result.answers()).extracting(GradedAnswer::correct).containsExactly(true, true, false);
        assertThat(result.answers()).extracting(a -> a.question().getId()).containsExactly(1L, 2L, 3L);
    }

    @Test void lowercaseOptionIsAccepted() {
        GradedAttempt result = grader.grade(questions, List.of(answer(1, "A"), answer(2, "b"), answer(3, "C")), now);

        assertThat(result.answers().get(1).chosenOption()).isEqualTo("B");
        assertThat(result.answers().get(1).correct()).isTrue();
    }

    @Test void missingAnswerIsRejected() {
        assertBadRequest(List.of(answer(1, "A"), answer(2, "B")), "Răspunde la toate întrebările");
    }

    @Test void duplicateAnswerIsRejected() {
        assertBadRequest(List.of(answer(1, "A"), answer(1, "B"), answer(3, "C")), "Întrebarea 1 are două răspunsuri");
    }

    @Test void answerToAForeignQuestionIsRejected() {
        assertBadRequest(List.of(answer(1, "A"), answer(2, "B"), answer(99, "C")), "Întrebarea 99 nu e în quiz");
    }

    @Test void invalidOptionIsRejected() {
        assertBadRequest(List.of(answer(1, "A"), answer(2, "E"), answer(3, "C")), "Varianta trebuie să fie A, B, C sau D");
    }

    @Test void missingOrFutureAnsweredAtBecomesNow() {
        GradedAttempt result = grader.grade(questions, List.of(
                new AnswerRequest(1L, "A", null),
                new AnswerRequest(2L, "B", now.plusMinutes(5)),
                new AnswerRequest(3L, "C", now.minusMinutes(2))), now);

        assertThat(result.answers()).extracting(GradedAnswer::answeredAt)
                .containsExactly(now, now, now.minusMinutes(2));
    }

    private void assertBadRequest(List<AnswerRequest> answers, String message) {
        assertThatThrownBy(() -> grader.grade(questions, answers, now))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    private static AnswerRequest answer(long questionId, String option) {
        return new AnswerRequest(questionId, option, null);
    }
}
