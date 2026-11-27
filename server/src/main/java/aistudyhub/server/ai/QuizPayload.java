package aistudyhub.server.ai;

import java.util.List;

/** Forma JSON pe care o cere schema quiz-ului: { "questions": [ ... ] }. */
public record QuizPayload(List<GeneratedQuestion> questions) {
}
