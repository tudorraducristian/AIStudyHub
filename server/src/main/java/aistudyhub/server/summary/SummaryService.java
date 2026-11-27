package aistudyhub.server.summary;

import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.document.DocumentService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Tiparul 2, repetat: create salveaza randul PROCESSING si se termina; textul il scrie SummaryWorker. */
@Service
public class SummaryService {
    private final SummaryRepository summaryRepository;
    private final DocumentService documentService;
    private final Clock clock;

    public SummaryService(SummaryRepository summaryRepository, DocumentService documentService, Clock clock) {
        this.summaryRepository = summaryRepository;
        this.documentService = documentService;
        this.clock = clock;
    }

    /** Documentul trebuie sa fie READY, altfel 409: AI-ul are nevoie de textul extras. */
    public SummaryDto create(Long userId, Long documentId) {
        Document document = documentService.getReady(userId, documentId);
        Summary summary = new Summary();
        summary.setDocument(document);
        summary.setStatus(ProcessingStatus.PROCESSING);
        summary.setCreatedAt(LocalDateTime.now(clock));
        return SummaryDto.from(summaryRepository.save(summary));
    }

    /** Tot istoricul, inclusiv rezumatele esuate (D24). Cele mai noi intai. */
    public List<SummaryDto> list(Long userId, Long documentId) {
        Document document = documentService.getOwned(userId, documentId);
        return summaryRepository.findByDocumentIdOrderByCreatedAtDescIdDesc(document.getId()).stream()
                .map(SummaryDto::from)
                .toList();
    }
}
