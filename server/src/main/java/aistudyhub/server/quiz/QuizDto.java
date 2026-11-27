package aistudyhub.server.quiz;

import aistudyhub.server.common.ProcessingStatus;

import java.time.LocalDateTime;

public record QuizDto(Long id, Long documentId, String documentTitle, Long courseId, String courseName, String title,
                      ProcessingStatus status, long questionCount, LocalDateTime createdAt) {
    public static QuizDto from(Quiz q, long questionCount) {
        return new QuizDto(q.getId(), q.getDocument().getId(), q.getDocument().getTitle(),
                q.getDocument().getCourse().getId(), q.getDocument().getCourse().getName(), q.getTitle(),
                q.getStatus(), questionCount, q.getCreatedAt());
    }
}
