package aistudyhub.server.summary;

import aistudyhub.server.common.ProcessingStatus;

import java.time.LocalDateTime;

public record SummaryDto(Long id, String content, String modelName, ProcessingStatus status, LocalDateTime createdAt) {
    public static SummaryDto from(Summary s) {
        return new SummaryDto(s.getId(), s.getContent(), s.getModelName(), s.getStatus(), s.getCreatedAt());
    }
}
