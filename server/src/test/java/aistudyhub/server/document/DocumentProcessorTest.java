package aistudyhub.server.document;

import aistudyhub.server.Fixtures;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentProcessorTest {
    DocumentRepository repo = mock(DocumentRepository.class);
    PdfTextExtractor extractor = mock(PdfTextExtractor.class);
    PdfStorage storage = mock(PdfStorage.class);
    NotificationService notifications = mock(NotificationService.class);
    DocumentProcessor processor = new DocumentProcessor(repo, extractor, storage, notifications);

    Document document = Fixtures.document(3L, Fixtures.course(2L, Fixtures.user(5L)), "Curs 3",
            ProcessingStatus.PROCESSING, null);
    Path path = Path.of("uploads", "doc-3.pdf");
    Map<String, Object> data = Map.of("documentId", 3L, "courseId", 2L);

    @BeforeEach void documentExists() {
        when(repo.findById(3L)).thenReturn(Optional.of(document));
        when(storage.resolve("doc-3.pdf")).thenReturn(path);
    }

    @Test void readyDocumentGetsTextAndNotification() {
        when(extractor.extract(path)).thenReturn(new ExtractedPdf("text", 4));

        processor.process(3L);

        assertThat(document.getStatus()).isEqualTo(ProcessingStatus.READY);
        assertThat(document.getExtractedText()).isEqualTo("text");
        assertThat(document.getPageCount()).isEqualTo(4);
        verify(repo).save(document);
        verify(notifications).notify(5L, NotificationType.DOCUMENT_READY, "Documentul „Curs 3” e gata.", data);
    }

    @Test void scannedPdfFailsWithItsMessage() {
        when(extractor.extract(path)).thenThrow(new PdfExtractionException("PDF-ul pare scanat"));

        processor.process(3L);

        assertThat(document.getStatus()).isEqualTo(ProcessingStatus.FAILED);
        assertThat(document.getErrorMessage()).isEqualTo("PDF-ul pare scanat");
        verify(repo).save(document);
        verify(notifications).notify(5L, NotificationType.DOCUMENT_FAILED,
                "Documentul „Curs 3” n-a putut fi procesat: PDF-ul pare scanat", data);
    }

    @Test void unexpectedErrorStillEndsInFailed() {
        when(extractor.extract(path)).thenThrow(new RuntimeException("disc plin"));

        processor.process(3L);

        assertThat(document.getStatus()).isEqualTo(ProcessingStatus.FAILED);
        assertThat(document.getErrorMessage()).isEqualTo("Eroare neașteptată la procesare");
        verify(notifications).notify(5L, NotificationType.DOCUMENT_FAILED,
                "Documentul „Curs 3” n-a putut fi procesat: Eroare neașteptată la procesare", data);
    }

    @Test void deletedDocumentIsIgnored() {
        when(repo.findById(3L)).thenReturn(Optional.empty());

        processor.process(3L);

        verify(repo, never()).save(any());
        verify(notifications, never()).notify(anyLong(), any(), anyString(), anyMap());
    }
}
