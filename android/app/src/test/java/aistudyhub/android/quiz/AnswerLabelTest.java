package aistudyhub.android.quiz;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AnswerLabelTest {

    @Test
    public void correctAnswerGetsCheckMark() {
        assertEquals("✓ Corect", AnswerLabel.of(true));
    }

    @Test
    public void wrongAnswerGetsCross() {
        assertEquals("✗ Greșit", AnswerLabel.of(false));
    }
}
