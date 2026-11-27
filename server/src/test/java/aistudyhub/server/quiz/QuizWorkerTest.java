package aistudyhub.server.quiz;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.AiException;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuizWorkerTest {
    QuizRepository quizzes = mock(QuizRepository.class);
    AiClient ai = mock(AiClient.class);
    QuizService quizService = mock(QuizService.class);
    NotificationService notifications = mock(NotificationService.class);
    QuizWorker worker = new QuizWorker(quizzes, ai, new TextLimiter(TestProperties.defaults()), new QuizValidator(),
            quizService, notifications);

    Document document = Fixtures.document(3L, Fixtures.course(2L, Fixtures.user(5L)), "Curs 3",
            ProcessingStatus.READY, "abc");
    Quiz quiz = Fixtures.quiz(7L, document, "Quiz: Curs 3", ProcessingStatus.PROCESSING);
    Map<String, Object> data = Map.of("documentId", 3L, "quizId", 7L);

    @BeforeEach void quizExists() {
        when(quizzes.findById(7L)).thenReturn(Optional.of(quiz));
    }

    @Test void validFirstTimeIsSaved() {
        when(ai.generateQuiz("abc", 5)).thenReturn(QuizValidatorTest.valid(5));

        worker.generate(7L, 5);

        verify(quizService).completeGeneration(7L, QuizValidatorTest.valid(5));
        verify(notifications).notify(5L, NotificationType.QUIZ_READY, "Quiz-ul „Quiz: Curs 3” e gata.", data);
    }

    @Test void invalidThenValidRetriesOnce() {
        when(ai.generateQuiz("abc", 5)).thenReturn(QuizValidatorTest.valid(4), QuizValidatorTest.valid(5));

        worker.generate(7L, 5);

        verify(ai, times(2)).generateQuiz("abc", 5);
        verify(quizService, times(1)).completeGeneration(eq(7L), anyList());
        verify(notifications).notify(5L, NotificationType.QUIZ_READY, "Quiz-ul „Quiz: Curs 3” e gata.", data);
    }

    @Test void invalidTwiceFails() {
        when(ai.generateQuiz("abc", 5)).thenReturn(QuizValidatorTest.valid(4));

        worker.generate(7L, 5);

        verify(ai, times(2)).generateQuiz("abc", 5);
        verify(quizService, never()).completeGeneration(anyLong(), anyList());
        verify(quizService).markFailed(7L);
        verify(notifications).notify(5L, NotificationType.QUIZ_FAILED, "Quiz-ul „Quiz: Curs 3” n-a putut fi generat.", data);
    }

    @Test void aiExceptionCountsAsAFailedTry() {
        when(ai.generateQuiz("abc", 5)).thenThrow(new AiException("timeout")).thenReturn(QuizValidatorTest.valid(5));

        worker.generate(7L, 5);

        verify(quizService, times(1)).completeGeneration(eq(7L), anyList());
        verify(quizService, never()).markFailed(anyLong());
    }

    @Test void unexpectedErrorEndsInFailed() {
        when(ai.generateQuiz("abc", 5)).thenReturn(QuizValidatorTest.valid(5));
        doThrow(new RuntimeException("baza cazuta")).when(quizService).completeGeneration(eq(7L), anyList());

        worker.generate(7L, 5);

        verify(quizService).markFailed(7L);
        verify(notifications).notify(5L, NotificationType.QUIZ_FAILED, "Quiz-ul „Quiz: Curs 3” n-a putut fi generat.", data);
        verify(notifications, never()).notify(anyLong(), eq(NotificationType.QUIZ_READY), anyString(), anyMap());
    }

    @Test void deletedQuizIsIgnored() {
        when(quizzes.findById(7L)).thenReturn(Optional.empty());

        worker.generate(7L, 5);

        verify(ai, never()).generateQuiz(anyString(), anyInt());
        verify(quizService, never()).markFailed(anyLong());
        verify(notifications, never()).notify(anyLong(), any(), anyString(), anyMap());
    }
}
