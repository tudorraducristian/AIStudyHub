package aistudyhub.server.document;

import aistudyhub.server.auth.AuthInterceptor;
import aistudyhub.server.common.ProcessingStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Endpoint-ul complex 1 (upload-ul) si CRUD 5-7: lista, detaliul si stergerea documentelor. */
@RestController
public class DocumentController {
    private final DocumentService documentService;
    private final DocumentProcessor documentProcessor;

    public DocumentController(DocumentService documentService, DocumentProcessor documentProcessor) {
        this.documentService = documentService;
        this.documentProcessor = documentProcessor;
    }

    /**
     * Chelnerul ia comanda: service-ul salveaza randul PROCESSING si se termina, apoi controller-ul
     * da comanda bucatarului si raspunde imediat cu 202 (D40). Rezultatul vine pe WebSocket.
     */
    @PostMapping(path = "/api/courses/{courseId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DocumentDto upload(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                              @PathVariable Long courseId,
                              @RequestParam("file") MultipartFile file,
                              @RequestParam(required = false) String title) {
        DocumentDto document = documentService.upload(userId, courseId, file, title);
        documentProcessor.process(document.id());
        return document;
    }

    @GetMapping("/api/documents")
    public List<DocumentDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                  @RequestParam(required = false) Long courseId,
                                  @RequestParam(required = false) ProcessingStatus status,
                                  @RequestParam(required = false) String search) {
        return documentService.list(userId, courseId, status, search);
    }

    @GetMapping("/api/documents/{id}")
    public DocumentDetailDto get(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        return documentService.get(userId, id);
    }

    @DeleteMapping("/api/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        documentService.delete(userId, id);
    }
}
