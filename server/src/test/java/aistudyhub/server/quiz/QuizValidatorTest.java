package aistudyhub.server.quiz;

import aistudyhub.server.ai.GeneratedQuestion;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuizValidatorTest {
    QuizValidator validator = new QuizValidator();

    @Test void acceptsExactCountAndCleansValues() {
        List<GeneratedQuestion> questions = valid(5);
        questions.set(0, new GeneratedQuestion("  Ce e un socket?  ", " A1 ", "B1", "C1", "D1 ", " b ", " Pentru ca. "));

        List<GeneratedQuestion> cleaned = validator.validate(questions, 5);

        assertThat(cleaned).hasSize(5);
        assertThat(cleaned.get(0)).isEqualTo(new GeneratedQuestion("Ce e un socket?", "A1", "B1", "C1", "D1", "B", "Pentru ca."));
    }

    @Test void rejectsWrongCount() {
        assertThatThrownBy(() -> validator.validate(valid(4), 5))
                .isInstanceOf(InvalidQuizException.class)
                .hasMessageContaining("5");
    }

    @Test void rejectsBlankTextOptionOrExplanation() {
        for (int field = 0; field < 6; field++) {
            List<GeneratedQuestion> questions = valid(3);
            String[] v = {"Text", "A", "B", "C", "D", "Explicatie"};
            v[field] = field % 2 == 0 ? " " : null;
            questions.set(1, new GeneratedQuestion(v[0], v[1], v[2], v[3], v[4], "A", v[5]));
            int broken = field;
            assertThatThrownBy(() -> validator.validate(questions, 3))
                    .as("campul %d gol", broken)
                    .isInstanceOf(InvalidQuizException.class);
        }
    }

    @Test void rejectsCorrectOptionOutsideAtoD() {
        for (String option : Arrays.asList("E", "", null, "AB")) {
            List<GeneratedQuestion> questions = valid(3);
            questions.set(2, new GeneratedQuestion("Text", "A", "B", "C", "D", option, "Explicatie"));
            assertThatThrownBy(() -> validator.validate(questions, 3))
                    .as("varianta %s", option)
                    .isInstanceOf(InvalidQuizException.class);
        }
    }

    @Test void rejectsMissingList() {
        assertThatThrownBy(() -> validator.validate(null, 5)).isInstanceOf(InvalidQuizException.class);
    }

    static List<GeneratedQuestion> valid(int count) {
        List<GeneratedQuestion> questions = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            questions.add(new GeneratedQuestion("Intrebarea " + i, "A", "B", "C", "D",
                    String.valueOf("ABCD".charAt((i - 1) % 4)), "Explicatia " + i));
        }
        return questions;
    }
}
