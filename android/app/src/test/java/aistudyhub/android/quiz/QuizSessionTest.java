package aistudyhub.android.quiz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import aistudyhub.android.net.dto.Question;
import aistudyhub.android.net.dto.SubmitAttemptRequest;

/** Logica quiz-ului fara ecran (D58): raspunsurile, ordinea, cererea de la final. */
public class QuizSessionTest {

    private final LocalDateTime t0 = LocalDateTime.of(2026, 11, 5, 14, 30, 0);
    private final QuizSession session = new QuizSession(questions(11L, 12L, 13L), t0);

    private static List<Question> questions(Long... ids) {
        Question[] list = new Question[ids.length];
        for (int i = 0; i < ids.length; i++) {
            Question q = new Question();
            q.id = ids[i];
            q.text = "Intrebarea " + ids[i];
            list[i] = q;
        }
        return Arrays.asList(list);
    }

    @Test
    public void startsAtFirstQuestion() {
        assertEquals(0, session.index());
        assertEquals(3, session.total());
        assertEquals(11L, (long) session.current().id);
        assertNull(session.chosen());
        assertFalse(session.canGoNext());
    }

    @Test
    public void choosingRecordsOptionAndTime() {
        session.choose("B", t0.plusSeconds(20));
        assertEquals("B", session.chosen());
        assertTrue(session.canGoNext());
    }

    @Test
    public void cannotAdvanceWithoutAnswer() {
        assertThrows(IllegalStateException.class, session::next);
    }

    @Test
    public void previousKeepsAnswers() {
        session.choose("A", t0.plusSeconds(5));
        session.next();
        session.choose("C", t0.plusSeconds(10));
        session.previous();
        assertEquals("A", session.chosen());
        session.next();
        assertEquals("C", session.chosen());
    }

    @Test
    public void changingAnswerUpdatesTime() {
        session.choose("A", t0.plusSeconds(10));
        session.choose("B", t0.plusSeconds(30));
        SubmitAttemptRequest r = session.toRequest();
        assertEquals("B", r.answers.get(0).chosenOption);
        assertEquals("2026-11-05T14:30:30", r.answers.get(0).answeredAt);
    }

    @Test
    public void allAnsweredOnlyWhenEveryQuestionHasOne() {
        session.choose("A", t0.plusSeconds(1));
        session.next();
        session.choose("B", t0.plusSeconds(2));
        session.next();
        assertTrue(session.isLast());
        assertFalse(session.allAnswered());
        session.choose("C", t0.plusSeconds(3));
        assertTrue(session.allAnswered());
    }

    @Test
    public void requestHasAllAnswersInOrderWithLocalTimes() {
        session.choose("A", t0.plusSeconds(10));
        session.next();
        session.choose("B", t0.plusSeconds(20));
        session.next();
        session.choose("D", t0.plusSeconds(30));
        SubmitAttemptRequest r = session.toRequest();
        assertEquals("2026-11-05T14:30:00", r.startedAt);
        assertEquals(3, r.answers.size());
        assertEquals(11L, (long) r.answers.get(0).questionId);
        assertEquals("D", r.answers.get(2).chosenOption);
        assertEquals("2026-11-05T14:30:30", r.answers.get(2).answeredAt);
    }
}
