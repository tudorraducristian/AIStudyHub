package aistudyhub.server;

import aistudyhub.server.attempt.QuizAttempt;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.conversation.Conversation;
import aistudyhub.server.course.Course;
import aistudyhub.server.course.CourseRepository;
import aistudyhub.server.document.Document;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.quiz.QuizRepository;
import aistudyhub.server.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Stergerea in cascada o face baza de date, prin @OnDelete pe relatiile copil -> parinte (D39).
 * Testul ruleaza pe H2, cu schema facuta de Hibernate: daca trece, @OnDelete a ajuns in schema.
 */
@DataJpaTest
class CascadeDeletionTest {
    @Autowired TestEntityManager em;
    @Autowired QuizRepository quizzes;
    @Autowired CourseRepository courses;
    TestData data;

    @BeforeEach void setUp() {
        data = new TestData(em);
    }

    @Test void deletingAQuizRemovesQuestionsAttemptsAndAnswers() {
        User ana = data.user("ana@test.ro");
        Document document = data.document(data.course(ana, "SCD"), ProcessingStatus.READY);
        Quiz quiz = data.quiz(document, "Quiz 1", ProcessingStatus.READY);
        Question q1 = data.question(quiz, "A");
        Question q2 = data.question(quiz, "B");
        QuizAttempt attempt = data.attempt(quiz, ana, 1, 2);
        data.answer(attempt, q1, true);
        data.answer(attempt, q2, false);
        Quiz other = data.quiz(document, "Quiz 2", ProcessingStatus.READY);
        data.question(other, "C");
        em.flush();
        em.clear();

        quizzes.delete(quizzes.findById(quiz.getId()).orElseThrow());
        em.flush();
        em.clear();

        assertThat(count("Question", "quiz.id", quiz.getId())).isZero();
        assertThat(count("QuizAttempt", "quiz.id", quiz.getId())).isZero();
        assertThat(count("AttemptAnswer", "attempt.id", attempt.getId())).isZero();
        assertThat(quizzes.findById(other.getId())).isPresent();
        assertThat(count("Question", "quiz.id", other.getId())).isEqualTo(1);
    }

    @Test void deletingACourseRemovesEverythingBelowButKeepsNotifications() {
        User ana = data.user("ana@test.ro");
        Course course = data.course(ana, "SCD");
        Document document = data.document(course, ProcessingStatus.READY);
        data.summary(document, ProcessingStatus.READY);
        Conversation conversation = data.conversation(ana, document);
        data.message(conversation);
        Quiz quiz = data.quiz(document, "Quiz", ProcessingStatus.READY);
        Question question = data.question(quiz, "A");
        data.answer(data.attempt(quiz, ana, 1, 1), question, true);
        data.notification(ana);
        em.flush();
        em.clear();

        courses.delete(courses.findById(course.getId()).orElseThrow());
        em.flush();
        em.clear();

        for (String entity : new String[] {"Document", "Summary", "Conversation", "ChatMessage", "Quiz", "Question",
                "QuizAttempt", "AttemptAnswer"}) {
            assertThat(countAll(entity)).as(entity).isZero();
        }
        assertThat(countAll("Notification")).isEqualTo(1);
        assertThat(countAll("User")).isEqualTo(1);
    }

    private long count(String entity, String field, Long id) {
        return em.getEntityManager()
                .createQuery("select count(x) from " + entity + " x where x." + field + " = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
    }

    private long countAll(String entity) {
        return em.getEntityManager().createQuery("select count(x) from " + entity + " x", Long.class).getSingleResult();
    }
}
