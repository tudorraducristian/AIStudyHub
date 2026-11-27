package aistudyhub.server.document;

import aistudyhub.server.common.ProcessingStatus;

import java.time.LocalDateTime;

/**
 * Fisa unui singur document: ce are DocumentDto, plus cate caractere s-au extras (textLength)
 * si cate vede AI-ul (aiChars), pentru „AI-ul a vazut primele X din Y caractere”.
 */
public record DocumentDetailDto(Long id, Long courseId, String courseName, String title, String originalFilename,
                                ProcessingStatus status, Integer pageCount, String errorMessage,
                                LocalDateTime uploadedAt, int textLength, int aiChars) {
}
