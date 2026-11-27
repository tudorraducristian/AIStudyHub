package aistudyhub.server.document;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.CourseService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentServiceUploadTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    DocumentRepository repo = mock(DocumentRepository.class);
    CourseService courses = mock(CourseService.class);
    PdfStorage storage = mock(PdfStorage.class);
    DocumentService service = new DocumentService(repo, courses, storage,
            new TextLimiter(TestProperties.defaults()), clock);

    byte[] pdfBytes = "%PDF-1.7 continut".getBytes(StandardCharsets.US_ASCII);

    @Test void uploadSavesProcessingDocumentWithDefaultTitle() {
        MockMultipartFile file = new MockMultipartFile("file", "Curs 3.PDF", "application/pdf", pdfBytes);
        when(courses.getOwned(5L, 2L)).thenReturn(Fixtures.course(2L, Fixtures.user(5L)));
        when(storage.save(file)).thenReturn("abc.pdf");
        when(repo.save(any())).thenAnswer(i -> {
            Document d = i.getArgument(0);
            d.setId(3L);
            return d;
        });

        DocumentDto dto = service.upload(5L, 2L, file, null);

        ArgumentCaptor<Document> saved = ArgumentCaptor.forClass(Document.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getStoredPath()).isEqualTo("abc.pdf");
        assertThat(dto).isEqualTo(new DocumentDto(3L, 2L, "Curs 2", "Curs 3", "Curs 3.PDF",
                ProcessingStatus.PROCESSING, null, null, LocalDateTime.of(2026, 11, 2, 10, 0)));
    }

    @Test void nonPdfIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "note.pdf", "application/pdf",
                "hello".getBytes(StandardCharsets.US_ASCII));
        assertBadRequest(() -> service.upload(5L, 2L, file, null), "Fișierul nu e PDF");
        verify(storage, never()).save(any());
    }

    @Test void emptyFileIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "gol.pdf", "application/pdf", new byte[0]);
        assertBadRequest(() -> service.upload(5L, 2L, file, null), "Alege un fișier PDF");
        verify(storage, never()).save(any());
    }

    @Test void titleOver200CharsIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "curs.pdf", "application/pdf", pdfBytes);
        assertBadRequest(() -> service.upload(5L, 2L, file, "x".repeat(201)), "Titlul are maximum 200 de caractere");
        verify(storage, never()).save(any());
    }

    @Test void courseOfAnotherUserGives404() {
        MockMultipartFile file = new MockMultipartFile("file", "curs.pdf", "application/pdf", pdfBytes);
        when(courses.getOwned(5L, 2L)).thenThrow(ApiException.notFound("Cursul nu există"));

        assertThatThrownBy(() -> service.upload(5L, 2L, file, null))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(404);
                    assertThat(e.getMessage()).isEqualTo("Cursul nu există");
                });
        verify(storage, never()).save(any());
    }

    private void assertBadRequest(Runnable call, String message) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }
}
