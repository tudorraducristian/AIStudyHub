package aistudyhub.server.course;

import aistudyhub.server.common.ApiException;
import aistudyhub.server.document.DocumentRepository;
import aistudyhub.server.document.PdfStorage;
import aistudyhub.server.user.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Regulile cursurilor. Fiecare metoda primeste userId, ca un utilizator sa atinga doar cursurile lui. */
@Service
public class CourseService {
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final PdfStorage pdfStorage;
    private final Clock clock;

    public CourseService(CourseRepository courseRepository, UserRepository userRepository,
                         DocumentRepository documentRepository, PdfStorage pdfStorage, Clock clock) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.pdfStorage = pdfStorage;
        this.clock = clock;
    }

    public List<CourseDto> list(Long userId, String search) {
        String text = search == null ? "" : search.strip();
        return courseRepository.findByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(userId, text).stream()
                .map(CourseDto::from)
                .toList();
    }

    public CourseDto create(Long userId, CourseRequest request) {
        Course course = new Course();
        // getReferenceById nu citeste utilizatorul din baza: ajunge id-ul, pentru coloana user_id.
        course.setUser(userRepository.getReferenceById(userId));
        course.setName(request.name().strip());
        course.setDescription(cleanDescription(request.description()));
        course.setCreatedAt(LocalDateTime.now(clock));
        return CourseDto.from(courseRepository.save(course));
    }

    public CourseDto update(Long userId, Long id, CourseRequest request) {
        Course course = getOwned(userId, id);
        course.setName(request.name().strip());
        course.setDescription(cleanDescription(request.description()));
        return CourseDto.from(courseRepository.save(course));
    }

    /**
     * Documentele, rezumatele si quiz-urile cursului le sterge MySQL, prin ON DELETE CASCADE (D39).
     * Fisierele PDF nu sunt in baza: numele lor se iau inainte, iar fisierele se sterg dupa randuri.
     */
    public void delete(Long userId, Long id) {
        Course course = getOwned(userId, id);
        List<String> storedPaths = documentRepository.findStoredPathsByCourseId(course.getId());
        courseRepository.delete(course);
        storedPaths.forEach(pdfStorage::delete);
    }

    /** Cursul, doar daca e al utilizatorului. Cursul altcuiva raspunde la fel ca unul inexistent: 404 (D26). */
    public Course getOwned(Long userId, Long id) {
        return courseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Cursul nu există"));
    }

    private static String cleanDescription(String description) {
        return description == null || description.isBlank() ? null : description.strip();
    }
}
