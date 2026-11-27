package aistudyhub.server.ai;

import java.util.List;

/**
 * Priza AI-ului: restul serverului cere doar un rezumat, un raspuns sau un quiz, fara sa stie ce AI e in spate.
 * Pana la faza 4 raspunde FakeAiClient; la faza 4 vine OllamaClient. Erorile ies ca AiException.
 */
public interface AiClient {
    String summarize(String documentText);

    String answer(String documentText, List<ChatTurn> history, String question);

    List<GeneratedQuestion> generateQuiz(String documentText, int questionCount);

    String modelName();
}
