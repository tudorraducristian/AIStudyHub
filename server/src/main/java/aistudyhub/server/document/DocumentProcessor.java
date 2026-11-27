package aistudyhub.server.document;

import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Bucatarul: scoate textul din PDF pe un fir din fundal. Sta in alta clasa decat cine il cheama,
 * fiindcă @Async functioneaza doar cand apelul trece printre doua obiecte Spring.
 */
@Component
public class DocumentProcessor {
    private static final Logger log = LoggerFactory.getLogger(DocumentProcessor.class);
    static final String UNEXPECTED = "Eroare neașteptată la procesare";

    private final DocumentRepository documentRepository;
    private final PdfTextExtractor pdfTextExtractor;
    private final PdfStorage pdfStorage;
    private final NotificationService notificationService;

    public DocumentProcessor(DocumentRepository documentRepository, PdfTextExtractor pdfTextExtractor,
                             PdfStorage pdfStorage, NotificationService notificationService) {
        this.documentRepository = documentRepository;
        this.pdfTextExtractor = pdfTextExtractor;
        this.pdfStorage = pdfStorage;
        this.notificationService = notificationService;
    }

    /**
     * Primeste doar id-ul si citeste randul din nou. Orice exceptie duce la FAILED, ca documentul
     * sa nu ramana niciodata PROCESSING. Daca documentul a fost sters intre timp, iese fara eroare.
     */
    @Async
    public void process(Long documentId) {
        Optional<Document> found = documentRepository.findById(documentId);
        if (found.isEmpty()) {
            return;
        }
        Document document = found.get();
        try {
            ExtractedPdf pdf = pdfTextExtractor.extract(pdfStorage.resolve(document.getStoredPath()));
            document.setExtractedText(pdf.text());
            document.setPageCount(pdf.pageCount());
            document.setErrorMessage(null);
            document.setStatus(ProcessingStatus.READY);
            documentRepository.save(document);
        } catch (PdfExtractionException e) {
            markFailed(document, e.getMessage());
            return;
        } catch (Exception e) {
            log.error("Documentul {} n-a putut fi procesat", documentId, e);
            markFailed(document, UNEXPECTED);
            return;
        }
        notificationService.notify(userId(document), NotificationType.DOCUMENT_READY,
                "Documentul „" + document.getTitle() + "” e gata.", data(document));
    }

    private void markFailed(Document document, String reason) {
        document.setExtractedText(null);
        document.setPageCount(null);
        document.setErrorMessage(reason);
        document.setStatus(ProcessingStatus.FAILED);
        try {
            documentRepository.save(document);
        } catch (Exception e) {
            // De obicei: documentul a fost sters intre timp. Nu mai e nimic de marcat.
            log.warn("Documentul {} nu a putut fi marcat FAILED", document.getId(), e);
            return;
        }
        notificationService.notify(userId(document), NotificationType.DOCUMENT_FAILED,
                "Documentul „" + document.getTitle() + "” n-a putut fi procesat: " + reason, data(document));
    }

    private static Long userId(Document document) {
        return document.getCourse().getUser().getId();
    }

    private static Map<String, Object> data(Document document) {
        return Map.of("documentId", document.getId(), "courseId", document.getCourse().getId());
    }
}
