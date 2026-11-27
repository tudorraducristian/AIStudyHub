package aistudyhub.server.quiz;

import aistudyhub.server.auth.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Complex 4 (quiz-ul generat) si CRUD 13-15 (lista, detaliul fara barem, stergerea). */
@RestController
public class QuizController {
    private final QuizService quizService;
    private final QuizWorker quizWorker;

    public QuizController(QuizService quizService, QuizWorker quizWorker) {
        this.quizService = quizService;
        this.quizWorker = quizWorker;
    }

    @PostMapping("/api/documents/{documentId}/quizzes")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public QuizDto create(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long documentId,
                          @Valid @RequestBody(required = false) CreateQuizRequest request) {
        QuizDto quiz = quizService.create(userId, documentId, request);
        int count = request == null ? CreateQuizRequest.DEFAULT_QUESTIONS : request.questionCountOrDefault();
        quizWorker.generate(quiz.id(), count);
        return quiz;
    }

    @GetMapping("/api/quizzes")
    public List<QuizDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                              @RequestParam(required = false) Long courseId,
                              @RequestParam(required = false) Long documentId,
                              @RequestParam(required = false) String search) {
        return quizService.list(userId, courseId, documentId, search);
    }

    @GetMapping("/api/quizzes/{id}")
    public QuizDetailDto get(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        return quizService.get(userId, id);
    }

    @DeleteMapping("/api/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        quizService.delete(userId, id);
    }
}
