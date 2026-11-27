package aistudyhub.server.summary;

import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/** Bucatarul rezumatelor: acelasi tipar ca DocumentProcessor, cu AI-ul in loc de PDFBox. */
@Component
public class SummaryWorker {
    private static final Logger log = LoggerFactory.getLogger(SummaryWorker.class);

    private final SummaryRepository summaryRepository;
    private final AiClient aiClient;
    private final TextLimiter textLimiter;
    private final NotificationService notificationService;

    public SummaryWorker(SummaryRepository summaryRepository, AiClient aiClient, TextLimiter textLimiter,
                         NotificationService notificationService) {
        this.summaryRepository = summaryRepository;
        this.aiClient = aiClient;
        this.textLimiter = textLimiter;
        this.notificationService = notificationService;
    }

    @Async
    public void summarize(Long summaryId) {
        Optional<Summary> found = summaryRepository.findById(summaryId);
        if (found.isEmpty()) {
            return;
        }
        Summary summary = found.get();
        summary.setModelName(aiClient.modelName());
        try {
            String text = textLimiter.limit(summary.getDocument().getExtractedText()).text();
            summary.setContent(aiClient.summarize(text));
            summary.setStatus(ProcessingStatus.READY);
            summaryRepository.save(summary);
        } catch (Exception e) {
            log.warn("Rezumatul {} a esuat: {}", summaryId, e.getMessage());
            markFailed(summary);
            return;
        }
        notificationService.notify(userId(summary), NotificationType.SUMMARY_READY,
                "Rezumatul pentru „" + summary.getDocument().getTitle() + "” e gata.", data(summary));
    }

    private void markFailed(Summary summary) {
        summary.setContent(null);
        summary.setStatus(ProcessingStatus.FAILED);
        try {
            summaryRepository.save(summary);
        } catch (Exception e) {
            log.warn("Rezumatul {} nu a putut fi marcat FAILED", summary.getId(), e);
            return;
        }
        notificationService.notify(userId(summary), NotificationType.SUMMARY_FAILED,
                "Rezumatul pentru „" + summary.getDocument().getTitle() + "” a eșuat.", data(summary));
    }

    private static Long userId(Summary summary) {
        return summary.getDocument().getCourse().getUser().getId();
    }

    private static Map<String, Object> data(Summary summary) {
        return Map.of("documentId", summary.getDocument().getId(), "summaryId", summary.getId());
    }
}
