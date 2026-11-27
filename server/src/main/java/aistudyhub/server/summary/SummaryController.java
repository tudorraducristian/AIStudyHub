package aistudyhub.server.summary;

import aistudyhub.server.auth.AuthInterceptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Complex 2 (rezumat nou, in fundal) si CRUD 8 (istoricul rezumatelor). */
@RestController
public class SummaryController {
    private final SummaryService summaryService;
    private final SummaryWorker summaryWorker;

    public SummaryController(SummaryService summaryService, SummaryWorker summaryWorker) {
        this.summaryService = summaryService;
        this.summaryWorker = summaryWorker;
    }

    @PostMapping("/api/documents/{documentId}/summaries")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SummaryDto create(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long documentId) {
        SummaryDto summary = summaryService.create(userId, documentId);
        summaryWorker.summarize(summary.id());
        return summary;
    }

    @GetMapping("/api/documents/{documentId}/summaries")
    public List<SummaryDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long documentId) {
        return summaryService.list(userId, documentId);
    }
}
