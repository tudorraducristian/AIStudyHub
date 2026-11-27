package aistudyhub.server.attempt;

import aistudyhub.server.Fixtures;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.QuestionRepository;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.quiz.QuizService;
import aistudyhub.server.user.User;
import aistudyhub.server.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttemptServiceTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    LocalDateTime now = LocalDateTime.of(2026, 11, 2, 10, 0);
    QuizService quizService = mock(QuizService.class);
    QuestionRepository questions = mock(QuestionRepository.class);
    QuizAttemptRepository attempts = mock(QuizAttemptRepository.class);
    AttemptAnswerRepository answers = mock(AttemptAnswerRepository.class);
    UserRepository users = mock(UserRepository.class);
    NotificationService notifications = mock(NotificationService.class);
    AttemptService service = new AttemptService(quizService, questions, attempts, answers, users, notifications,
            new Grader(), new TransactionTemplate(mock(PlatformTransactionManager.class)), clock);

    User user = Fixtures.user(5L);
    Document document = Fixtures.document(3L, Fixtures.course(2L, user), "Curs 3", ProcessingStatus.READY, "abc");
    Quiz quiz = Fixtures.quiz(7L, document, "Quiz: Curs 3", ProcessingStatus.READY);

    /** Raspunsurile corecte sunt A, B, C, D, A; Ana raspunde A, B, C, D, B: 4 din 5. */
    SubmitAttemptRequest fourOfFive = new SubmitAttemptRequest(now.minusMinutes(10), List.of(
            new AnswerRequest(1L, "A", null), new AnswerRequest(2L, "B", null), new AnswerRequest(3L, "C", null),
            new AnswerRequest(4L, "D", null), new AnswerRequest(5L, "B", null)));

    @BeforeEach void readyQuizWithFiveQuestions() {
        when(quizService.getOwned(5L, 7L)).thenReturn(quiz);
        List<Question> list = List.of(Fixtures.question(1L, quiz, "A"), Fixtures.question(2L, quiz, "B"),
                Fixtures.question(3L, quiz, "C"), Fixtures.question(4L, quiz, "D"), Fixtures.question(5L, quiz, "A"));
        when(questions.findByQuizIdOrderByIdAsc(7L)).thenReturn(list);
        when(users.getReferenceById(5L)).thenReturn(user);
        when(attempts.save(any())).thenAnswer(i -> {
            QuizAttempt a = i.getArgument(0);
            a.setId(11L);
            return a;
        });
    }

    @Test void notReadyQuizGives409() {
        quiz.setStatus(ProcessingStatus.PROCESSING);

        assertThatThrownBy(() -> service.submit(5L, 7L, fourOfFive))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(409);
                    assertThat(e.getMessage()).isEqualTo("Quiz-ul nu e încă gata");
                });
        verify(attempts, never()).save(any());
    }

    @Test void submitSavesAttemptAndAnswers() {
        service.submit(5L, 7L, fourOfFive);

        ArgumentCaptor<QuizAttempt> saved = ArgumentCaptor.forClass(QuizAttempt.class);
        verify(attempts).save(saved.capture());
        assertThat(saved.getValue().getScore()).isEqualTo(4);
        assertThat(saved.getValue().getTotalQuestions()).isEqualTo(5);
        assertThat(saved.getValue().getFinishedAt()).isEqualTo(now);
        assertThat(saved.getValue().getStartedAt()).isEqualTo(now.minusMinutes(10));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AttemptAnswer>> savedAnswers = ArgumentCaptor.forClass(List.class);
        verify(answers).saveAll(savedAnswers.capture());
        assertThat(savedAnswers.getValue()).hasSize(5);
        assertThat(savedAnswers.getValue()).allSatisfy(a -> assertThat(a.getAttempt()).isSameAs(saved.getValue()));
    }

    @Test void resultRevealsCorrectOptionsAndExplanations() {
        AttemptResultDto result = service.submit(5L, 7L, fourOfFive);

        assertThat(result.attemptId()).isEqualTo(11L);
        assertThat(result.score()).isEqualTo(4);
        assertThat(result.totalQuestions()).isEqualTo(5);
        assertThat(result.answers()).hasSize(5).allSatisfy(a -> {
            assertThat(a.correctOption()).isNotBlank();
            assertThat(a.explanation()).isNotBlank();
        });
        assertThat(result.answers().get(4)).isEqualTo(new AnswerResultDto(5L, "Întrebarea 5", "B", "A", false,
                "Răspunsul corect e A."));
    }

    @Test void notificationGoesOutAfterSaving() {
        service.submit(5L, 7L, fourOfFive);

        InOrder order = inOrder(attempts, notifications);
        order.verify(attempts).save(any());
        order.verify(notifications).notify(5L, NotificationType.ATTEMPT_GRADED, "Quiz: Curs 3, 4 din 5",
                Map.of("quizId", 7L, "attemptId", 11L, "score", 4, "total", 5));
    }

    @Test void futureStartedAtBecomesNow() {
        SubmitAttemptRequest future = new SubmitAttemptRequest(now.plusHours(1), fourOfFive.answers());

        service.submit(5L, 7L, future);

        ArgumentCaptor<QuizAttempt> saved = ArgumentCaptor.forClass(QuizAttempt.class);
        verify(attempts).save(saved.capture());
        assertThat(saved.getValue().getStartedAt()).isEqualTo(now);
    }
}
