package aistudyhub.server.ai;

import aistudyhub.server.TestProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FakeAiClientTest {
    FakeAiClient ai = new FakeAiClient(TestProperties.defaults()); // intarziere 0

    @Test void quizHasRequestedCountAndRotatesCorrectOption() {
        List<GeneratedQuestion> quiz = ai.generateQuiz("Un text.", 6);

        assertThat(quiz).hasSize(6);
        assertThat(quiz).extracting(GeneratedQuestion::correctOption).containsExactly("A", "B", "C", "D", "A", "B");
        assertThat(quiz).allSatisfy(q -> {
            assertThat(q.text()).startsWith("[AI fals]");
            assertThat(List.of(q.optionA(), q.optionB(), q.optionC(), q.optionD()))
                    .containsExactly("Varianta A", "Varianta B", "Varianta C", "Varianta D");
            assertThat(q.explanation()).isEqualTo("[AI fals] Răspunsul corect e " + q.correctOption() + ".");
        });
        assertThat(quiz.get(0).text()).isEqualTo("[AI fals] Întrebarea 1 din document");
    }

    @Test void summaryAndAnswerAreMarked() {
        assertThat(ai.summarize("Un text despre sisteme distribuite.")).startsWith("[AI fals]");
        assertThat(ai.answer("Un text.", List.of(new ChatTurn(ChatRole.USER, "Salut")), "Ce e un socket?"))
                .isEqualTo("[AI fals] Ai întrebat: „Ce e un socket?”.");
        assertThat(ai.modelName()).isEqualTo("fals");
    }

    @Test void markerTextSimulatesFailure() {
        String text = "Un PDF cu EROARE-AI in el.";
        assertThatThrownBy(() -> ai.summarize(text)).isInstanceOf(AiException.class);
        assertThatThrownBy(() -> ai.answer(text, List.of(), "Ceva?")).isInstanceOf(AiException.class);
        assertThatThrownBy(() -> ai.generateQuiz(text, 5)).isInstanceOf(AiException.class);
    }
}
