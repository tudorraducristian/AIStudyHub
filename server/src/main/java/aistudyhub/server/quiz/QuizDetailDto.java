package aistudyhub.server.quiz;

import aistudyhub.server.common.ProcessingStatus;

import java.time.LocalDateTime;
import java.util.List;

public record QuizDetailDto(Long id, Long documentId, String documentTitle, Long courseId, String courseName,
                            String title, ProcessingStatus status, List<QuestionDto> questions,
                            LocalDateTime createdAt) {
}
