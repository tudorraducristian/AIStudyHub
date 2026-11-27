package aistudyhub.server.summary;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.AiException;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

class SummaryWorkerTest {
    SummaryRepository repo = mock(SummaryRepository.class);
    AiClient ai = mock(AiClient.class);
    NotificationService notifications = mock(NotificationService.class);
    SummaryWorker worker = new SummaryWorker(repo, ai, new TextLimiter(TestProperties.defaults()), notifications);

    Document document = Fixtures.document(3L, Fixtures.course(2L, Fixtures.user(5L)), "Curs 3",
            ProcessingStatus.READY, "abc");
    Summary summary = Fixtures.summary(9L, document);
    Map<String, Object> data = Map.of("documentId", 3L, "summaryId", 9L);

    @BeforeEach void summaryExists() {
        when(repo.findById(9L)).thenReturn(Optional.of(summary));
        when(ai.modelName()).thenReturn("fals");
    }

    @Test void successfulSummaryIsReadyWithModelAndNotified() {
        when(ai.summarize("abc")).thenReturn("Rezumat");

        worker.summarize(9L);

        assertThat(summary.getStatus()).isEqualTo(ProcessingStatus.READY);
        assertThat(summary.getContent()).isEqualTo("Rezumat");
        assertThat(summary.getModelName()).isEqualTo("fals");
        verify(repo).save(summary);
        verify(notifications).notify(5L, NotificationType.SUMMARY_READY, "Rezumatul pentru „Curs 3” e gata.", data);
    }

    @Test void aiFailureMarksFailedAndNotifies() {
        when(ai.summarize("abc")).thenThrow(new AiException("model oprit"));

        worker.summarize(9L);

        assertThat(summary.getStatus()).isEqualTo(ProcessingStatus.FAILED);
        assertThat(summary.getContent()).isNull();
        verify(repo).save(summary);
        verify(notifications).notify(5L, NotificationType.SUMMARY_FAILED, "Rezumatul pentru „Curs 3” a eșuat.", data);
    }

    @Test void textIsLimitedBeforeAi() {
        SummaryWorker limited = new SummaryWorker(repo, ai, new TextLimiter(TestProperties.withMaxChars(20)), notifications);
        document.setExtractedText("cuvant ".repeat(15).strip()); // aproape 100 de caractere
        when(ai.summarize(anyString())).thenReturn("Rezumat");

        limited.summarize(9L);

        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(ai).summarize(sent.capture());
        assertThat(sent.getValue()).hasSizeLessThanOrEqualTo(20);
    }

    @Test void deletedSummaryIsIgnored() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        worker.summarize(9L);

        verify(repo, never()).save(any());
        verify(notifications, never()).notify(anyLong(), any(), anyString(), anyMap());
    }
}
