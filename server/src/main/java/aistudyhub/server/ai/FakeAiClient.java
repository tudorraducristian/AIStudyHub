package aistudyhub.server.ai;

import aistudyhub.server.config.AppProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Aparatul de test bagat in priza, pana la faza 4. Raspunde previzibil, marcat „[AI fals]”,
 * dupa o pauza configurabila, ca trecerea PROCESSING -> READY sa se vada in interfata.
 * Un text care contine EROARE-AI simuleaza un esec (D45), ca starile FAILED sa se poata verifica fara Ollama.
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "fake", matchIfMissing = true)
public class FakeAiClient implements AiClient {
    static final String FAILURE_MARKER = "EROARE-AI";
    private static final String OPTIONS = "ABCD";

    private final AppProperties appProperties;

    public FakeAiClient(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public String summarize(String documentText) {
        pretendToWork(documentText);
        return "[AI fals] Rezumat: " + documentText.substring(0, Math.min(200, documentText.length()));
    }

    @Override
    public String answer(String documentText, List<ChatTurn> history, String question) {
        pretendToWork(documentText);
        return "[AI fals] Ai întrebat: „" + question + "”.";
    }

    /** Raspunsul corect se roteste A, B, C, D, A..., ca notarea sa fie verificata pe toate variantele. */
    @Override
    public List<GeneratedQuestion> generateQuiz(String documentText, int questionCount) {
        pretendToWork(documentText);
        List<GeneratedQuestion> questions = new ArrayList<>();
        for (int i = 1; i <= questionCount; i++) {
            String correct = String.valueOf(OPTIONS.charAt((i - 1) % 4));
            questions.add(new GeneratedQuestion(
                    "[AI fals] Întrebarea " + i + " din document",
                    "Varianta A", "Varianta B", "Varianta C", "Varianta D",
                    correct,
                    "[AI fals] Răspunsul corect e " + correct + "."));
        }
        return questions;
    }

    @Override
    public String modelName() {
        return "fals";
    }

    private void pretendToWork(String documentText) {
        try {
            Thread.sleep(appProperties.ai().fakeDelayMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("[AI fals] întrerupt", e);
        }
        if (documentText.contains(FAILURE_MARKER)) {
            throw new AiException("[AI fals] eșec simulat");
        }
    }
}
