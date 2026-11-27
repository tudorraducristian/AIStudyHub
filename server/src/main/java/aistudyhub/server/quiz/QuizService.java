package aistudyhub.server.quiz;

import aistudyhub.server.ai.GeneratedQuestion;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.document.Document;
import aistudyhub.server.document.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Regulile quiz-urilor. Generarea propriu-zisa e in QuizWorker; aici sunt salvarile. */
@Service
public class QuizService {
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final DocumentService documentService;
    private final Clock clock;

    public QuizService(QuizRepository quizRepository, QuestionRepository questionRepository,
                       DocumentService documentService, Clock clock) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.documentService = documentService;
        this.clock = clock;
    }

    /** Complex 4, pasul 1: documentul trebuie sa fie READY; se salveaza quiz-ul PROCESSING, fara intrebari. */
    public QuizDto create(Long userId, Long documentId, CreateQuizRequest request) {
        Document document = documentService.getReady(userId, documentId);
        String title = request == null || request.title() == null || request.title().isBlank()
                ? "Quiz: " + document.getTitle()
                : request.title().strip();
        Quiz quiz = new Quiz();
        quiz.setDocument(document);
        quiz.setTitle(title.length() > 200 ? title.substring(0, 200) : title);
        quiz.setStatus(ProcessingStatus.PROCESSING);
        quiz.setCreatedAt(LocalDateTime.now(clock));
        return QuizDto.from(quizRepository.save(quiz), 0);
    }

    /**
     * Intrebarile si READY intra in aceeasi tranzactie: ori toate, ori nimic. Daca a cincea intrebare
     * nu se poate salva, nu ramane un quiz READY cu patru intrebari.
     */
    @Transactional
    public void completeGeneration(Long quizId, List<GeneratedQuestion> questions) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalStateException("Quiz-ul " + quizId + " a fost șters"));
        for (GeneratedQuestion g : questions) {
            Question question = new Question();
            question.setQuiz(quiz);
            question.setText(g.text());
            question.setOptionA(g.optionA());
            question.setOptionB(g.optionB());
            question.setOptionC(g.optionC());
            question.setOptionD(g.optionD());
            question.setCorrectOption(g.correctOption());
            question.setExplanation(g.explanation());
            questionRepository.save(question);
        }
        quiz.setStatus(ProcessingStatus.READY);
        quizRepository.save(quiz);
    }

    public void markFailed(Long quizId) {
        quizRepository.findById(quizId).ifPresent(quiz -> {
            quiz.setStatus(ProcessingStatus.FAILED);
            quizRepository.save(quiz);
        });
    }

    public List<QuizDto> list(Long userId, Long courseId, Long documentId, String search) {
        String text = search == null || search.isBlank() ? null : search.strip();
        return quizRepository.search(userId, courseId, documentId, text).stream()
                .map(q -> QuizDto.from(q, questionRepository.countByQuizId(q.getId())))
                .toList();
    }

    /** Intrebarile fara barem (D17): baremul apare abia in rezultatul incercarii. */
    public QuizDetailDto get(Long userId, Long id) {
        Quiz q = getOwned(userId, id);
        List<QuestionDto> questions = questionRepository.findByQuizIdOrderByIdAsc(q.getId()).stream()
                .map(QuestionDto::from)
                .toList();
        return new QuizDetailDto(q.getId(), q.getDocument().getId(), q.getDocument().getTitle(),
                q.getDocument().getCourse().getId(), q.getDocument().getCourse().getName(), q.getTitle(),
                q.getStatus(), questions, q.getCreatedAt());
    }

    /** Intrebarile, incercarile si raspunsurile le sterge MySQL, prin cascada (D39). */
    public void delete(Long userId, Long id) {
        quizRepository.delete(getOwned(userId, id));
    }

    public Quiz getOwned(Long userId, Long id) {
        return quizRepository.findByIdAndDocumentCourseUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Quiz-ul nu există"));
    }
}
