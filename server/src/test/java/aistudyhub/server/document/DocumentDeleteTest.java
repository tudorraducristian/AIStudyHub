package aistudyhub.server.document;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.Course;
import aistudyhub.server.course.CourseRepository;
import aistudyhub.server.course.CourseService;
import aistudyhub.server.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentDeleteTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    DocumentRepository documents = mock(DocumentRepository.class);
    PdfStorage storage = mock(PdfStorage.class);
    CourseService courseServiceMock = mock(CourseService.class);
    CourseRepository courses = mock(CourseRepository.class);
    UserRepository users = mock(UserRepository.class);

    DocumentService documentService = new DocumentService(documents, courseServiceMock, storage,
            new TextLimiter(TestProperties.defaults()), clock);
    CourseService courseService = new CourseService(courses, users, documents, storage, clock);

    Course course = Fixtures.course(2L, Fixtures.user(5L));

    @Test void deletingADocumentRemovesTheRowThenTheFile() {
        Document document = Fixtures.document(3L, course, "Curs 3", ProcessingStatus.READY, "text");
        document.setStoredPath("abc.pdf");
        when(documents.findByIdAndCourseUserId(3L, 5L)).thenReturn(Optional.of(document));

        documentService.delete(5L, 3L);

        InOrder order = inOrder(documents, storage);
        order.verify(documents).delete(document);
        order.verify(storage).delete("abc.pdf");
    }

    @Test void deletingAnotherUsersDocumentGives404() {
        when(documents.findByIdAndCourseUserId(3L, 6L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> documentService.delete(6L, 3L))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(404);
                    assertThat(e.getMessage()).isEqualTo("Documentul nu există");
                });
        verify(storage, never()).delete(anyString());
    }

    @Test void deletingACourseRemovesTheFilesOfItsDocuments() {
        when(courses.findByIdAndUserId(2L, 5L)).thenReturn(Optional.of(course));
        when(documents.findStoredPathsByCourseId(2L)).thenReturn(List.of("a.pdf", "b.pdf"));

        courseService.delete(5L, 2L);

        InOrder order = inOrder(courses, storage);
        order.verify(courses).delete(course);
        order.verify(storage).delete("a.pdf");
        order.verify(storage).delete("b.pdf");
    }
}
