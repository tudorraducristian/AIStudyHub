package aistudyhub.server.attempt;

import java.util.List;

public record AttemptResultDto(Long attemptId, int score, int totalQuestions, List<AnswerResultDto> answers) {
}
