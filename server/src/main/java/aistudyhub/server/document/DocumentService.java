package aistudyhub.server.document;

import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.Course;
import aistudyhub.server.course.CourseService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** Regulile documentelor. Upload-ul doar salveaza fisierul si randul PROCESSING; textul il scoate DocumentProcessor. */
@Service
public class DocumentService {
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_TITLE = 200;

    private final DocumentRepository documentRepository;
    private final CourseService courseService;
    private final PdfStorage pdfStorage;
    private final TextLimiter textLimiter;
    private final Clock clock;

    public DocumentService(DocumentRepository documentRepository, CourseService courseService,
                           PdfStorage pdfStorage, TextLimiter textLimiter, Clock clock) {
        this.documentRepository = documentRepository;
        this.courseService = courseService;
        this.pdfStorage = pdfStorage;
        this.textLimiter = textLimiter;
        this.clock = clock;
    }

    /**
     * Pasul 1 din tiparul 2: salveaza randul PROCESSING si se termina. Cand metoda iese, randul e deja in baza,
     * iar controller-ul porneste abia apoi lucrul in fundal (D40).
     */
    public DocumentDto upload(Long userId, Long courseId, MultipartFile file, String title) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Alege un fișier PDF");
        }
        if (!startsWithPdfSignature(file)) {
            throw ApiException.badRequest("Fișierul nu e PDF");
        }
        String finalTitle = title == null || title.isBlank() ? defaultTitle(file.getOriginalFilename()) : title.strip();
        if (finalTitle.length() > MAX_TITLE) {
            throw ApiException.badRequest("Titlul are maximum 200 de caractere");
        }
        Course course = courseService.getOwned(userId, courseId);

        Document document = new Document();
        document.setCourse(course);
        document.setTitle(finalTitle);
        document.setOriginalFilename(originalName(file.getOriginalFilename()));
        document.setStoredPath(pdfStorage.save(file));
        document.setStatus(ProcessingStatus.PROCESSING);
        document.setUploadedAt(LocalDateTime.now(clock));
        return DocumentDto.from(documentRepository.save(document));
    }

    public List<DocumentDto> list(Long userId, Long courseId, ProcessingStatus status, String search) {
        String text = search == null || search.isBlank() ? null : search.strip();
        return documentRepository.search(userId, courseId, status, text).stream()
                .map(DocumentDto::from)
                .toList();
    }

    public DocumentDetailDto get(Long userId, Long id) {
        Document d = getOwned(userId, id);
        String text = d.getExtractedText();
        int textLength = text == null ? 0 : text.length();
        int aiChars = text == null || text.isEmpty() ? 0 : textLimiter.limit(text).text().length();
        return new DocumentDetailDto(d.getId(), d.getCourse().getId(), d.getCourse().getName(), d.getTitle(),
                d.getOriginalFilename(), d.getStatus(), d.getPageCount(), d.getErrorMessage(), d.getUploadedAt(),
                textLength, aiChars);
    }

    /**
     * Intai randul, in tranzactia lui repository.delete; MySQL sterge in cascada rezumatele, conversatiile
     * si quiz-urile (D39). Abia apoi fisierul: daca stergerea randului esueaza, PDF-ul ramane la locul lui.
     */
    public void delete(Long userId, Long id) {
        Document document = getOwned(userId, id);
        documentRepository.delete(document);
        pdfStorage.delete(document.getStoredPath());
    }

    /** Documentul, doar daca e al utilizatorului. Al altcuiva raspunde ca unul inexistent: 404 (D26). */
    public Document getOwned(Long userId, Long id) {
        return documentRepository.findByIdAndCourseUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Documentul nu există"));
    }

    /** Documentul, doar daca textul e deja extras: rezumatul, chat-ul si quiz-ul au nevoie de el. */
    public Document getReady(Long userId, Long id) {
        Document document = getOwned(userId, id);
        if (document.getStatus() != ProcessingStatus.READY) {
            throw ApiException.conflict("Documentul nu e încă gata");
        }
        return document;
    }

    /** Orice PDF incepe cu octetii %PDF-, indiferent de extensia numelui. */
    private static boolean startsWithPdfSignature(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return Arrays.equals(in.readNBytes(PDF_SIGNATURE.length), PDF_SIGNATURE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String defaultTitle(String originalFilename) {
        String title = originalName(originalFilename).replaceFirst("(?i)\\.pdf$", "").strip();
        title = title.isEmpty() ? "Document" : title;
        return title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title;
    }

    private static String originalName(String originalFilename) {
        String name = originalFilename == null || originalFilename.isBlank() ? "document.pdf" : originalFilename;
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }
}
