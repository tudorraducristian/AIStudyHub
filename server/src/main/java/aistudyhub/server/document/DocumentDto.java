package aistudyhub.server.document;

import aistudyhub.server.common.ProcessingStatus;

import java.time.LocalDateTime;

/** Fisa documentului din liste: fara textul extras, care poate avea zeci de mii de caractere. */
public record DocumentDto(Long id, Long courseId, String courseName, String title, String originalFilename,
                          ProcessingStatus status, Integer pageCount, String errorMessage,
                          LocalDateTime uploadedAt) {
    public static DocumentDto from(Document document) {
        return new DocumentDto(document.getId(), document.getCourse().getId(), document.getCourse().getName(),
                document.getTitle(), document.getOriginalFilename(), document.getStatus(),
                document.getPageCount(), document.getErrorMessage(), document.getUploadedAt());
    }
}
