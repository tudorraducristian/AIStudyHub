package aistudyhub.server.progress;

import aistudyhub.server.TestData;
import aistudyhub.server.attempt.QuizAttempt;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.Course;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Ana: „Baze de date”, fara incercari; „SCD”, un quiz cu q1, q2, q3 si doua incercari:
 * 1/3 (q1 gresit, q2 gresit, q3 corect) si 2/3 (q1 gresit, q2 corect, q3 corect).
 * Deci q1 e gresita de 2 ori, q2 o data, q3 niciodata. Bob: un curs propriu, cu o incercare 0/2.
 */
@DataJpaTest
class ProgressRepositoryTest {
    @Autowired TestEntityManager em;
    @Autowired ProgressRepository progress;

    User ana;
    Question q1;
    Question q2;

    @BeforeEach void twoUsersWithAttempts() {
        TestData data = new TestData(em);
        ana = data.user("ana@test.ro");
        data.course(ana, "Baze de date");
        Course scd = data.course(ana, "SCD");
        Quiz quiz = data.quiz(data.document(scd, ProcessingStatus.READY), "Quiz SCD", ProcessingStatus.READY);
        q1 = data.question(quiz, "A");
        q2 = data.question(quiz, "B");
        Question q3 = data.question(quiz, "C");
        QuizAttempt first = data.attempt(quiz, ana, 1, 3);
        data.answer(first, q1, false);
        data.answer(first, q2, false);
        data.answer(first, q3, true);
        QuizAttempt second = data.attempt(quiz, ana, 2, 3);
        data.answer(second, q1, false);
        data.answer(second, q2, true);
        data.answer(second, q3, true);

        User bob = data.user("bob@test.ro");
        Quiz bobQuiz = data.quiz(data.document(data.course(bob, "Cursul lui Bob"), ProcessingStatus.READY),
                "Quiz Bob", ProcessingStatus.READY);
        Question b1 = data.question(bobQuiz, "A");
        Question b2 = data.question(bobQuiz, "B");
        QuizAttempt bobAttempt = data.attempt(bobQuiz, bob, 0, 2);
        data.answer(bobAttempt, b1, false);
        data.answer(bobAttempt, b2, false);
        em.flush();
        em.clear();
    }

    @Test void courseProgressIncludesCoursesWithoutAttempts() {
        List<CourseProgressDto> result = progress.courseProgress(ana.getId());

        assertThat(result).extracting(CourseProgressDto::courseName).containsExactly("Baze de date", "SCD");
        assertThat(result.get(0).attemptCount()).isZero();
        assertThat(result.get(0).averagePercent()).isNull();
        assertThat(result.get(1).attemptCount()).isEqualTo(2);
        assertThat(result.get(1).averagePercent()).isCloseTo(50.0, within(0.01));
    }

    @Test void courseProgressIgnoresOtherUsers() {
        assertThat(progress.courseProgress(ana.getId()))
                .extracting(CourseProgressDto::courseName)
                .doesNotContain("Cursul lui Bob");
    }

    @Test void weakQuestionsAreOrderedByMistakes() {
        List<WeakQuestionDto> result = progress.weakQuestions(ana.getId(), PageRequest.of(0, 10));

        assertThat(result).extracting(WeakQuestionDto::questionId).containsExactly(q1.getId(), q2.getId());
        assertThat(result.get(0).timesAnswered()).isEqualTo(2);
        assertThat(result.get(0).timesWrong()).isEqualTo(2);
        assertThat(result.get(1).timesAnswered()).isEqualTo(2);
        assertThat(result.get(1).timesWrong()).isEqualTo(1);
        assertThat(result.get(0).quizTitle()).isEqualTo("Quiz SCD");
    }

    @Test void weakQuestionsRespectTheLimit() {
        assertThat(progress.weakQuestions(ana.getId(), PageRequest.of(0, 1)))
                .extracting(WeakQuestionDto::questionId)
                .containsExactly(q1.getId());
    }
}
