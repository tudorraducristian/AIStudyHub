package aistudyhub.server.attempt;

import java.time.LocalDateTime;

public record AttemptDto(Long id, Long quizId, String quizTitle, int score, int totalQuestions,
                         LocalDateTime startedAt, LocalDateTime finishedAt) {
    public static AttemptDto from(QuizAttempt a) {
        return new AttemptDto(a.getId(), a.getQuiz().getId(), a.getQuiz().getTitle(), a.getScore(),
                a.getTotalQuestions(), a.getStartedAt(), a.getFinishedAt());
    }
}
