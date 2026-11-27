package aistudyhub.server.attempt;

import aistudyhub.server.common.ApiException;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.QuestionRepository;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.quiz.QuizService;
import aistudyhub.server.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Tiparul 4: notarea. Se noteaza, se salveaza intr-o tranzactie, apoi se anunta (D40). */
@Service
public class AttemptService {
    private final QuizService quizService;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final Grader grader;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public AttemptService(QuizService quizService, QuestionRepository questionRepository,
                          QuizAttemptRepository quizAttemptRepository, AttemptAnswerRepository attemptAnswerRepository,
                          UserRepository userRepository, NotificationService notificationService, Grader grader,
                          TransactionTemplate transactionTemplate, Clock clock) {
        this.quizService = quizService;
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.grader = grader;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    public AttemptResultDto submit(Long userId, Long quizId, SubmitAttemptRequest request) {
        Quiz quiz = quizService.getOwned(userId, quizId);
        if (quiz.getStatus() != ProcessingStatus.READY) {
            throw ApiException.conflict("Quiz-ul nu e încă gata");
        }
        List<Question> questions = questionRepository.findByQuizIdOrderByIdAsc(quiz.getId());
        LocalDateTime now = LocalDateTime.now(clock);
        GradedAttempt graded = grader.grade(questions, request.answers(), now);
        LocalDateTime startedAt = request.startedAt() == null || request.startedAt().isAfter(now)
                ? now : request.startedAt();

        // Incercarea si raspunsurile ei: ori toate, ori nimic.
        QuizAttempt attempt = transactionTemplate.execute(status -> {
            QuizAttempt a = new QuizAttempt();
            a.setQuiz(quiz);
            a.setUser(userRepository.getReferenceById(userId));
            a.setScore(graded.score());
            a.setTotalQuestions(graded.total());
            a.setStartedAt(startedAt);
            a.setFinishedAt(now);
            QuizAttempt saved = quizAttemptRepository.save(a);
            attemptAnswerRepository.saveAll(graded.answers().stream().map(g -> {
                AttemptAnswer answer = new AttemptAnswer();
                answer.setAttempt(saved);
                answer.setQuestion(g.question());
                answer.setChosenOption(g.chosenOption());
                answer.setCorrect(g.correct());
                answer.setAnsweredAt(g.answeredAt());
                return answer;
            }).toList());
            return saved;
        });

        // Notificarea pleaca abia dupa commit: clientul care o primeste gaseste incercarea in baza.
        notificationService.notify(userId, NotificationType.ATTEMPT_GRADED,
                quiz.getTitle() + ", " + graded.score() + " din " + graded.total(),
                Map.of("quizId", quiz.getId(), "attemptId", attempt.getId(),
                        "score", graded.score(), "total", graded.total()));

        List<AnswerResultDto> results = graded.answers().stream()
                .map(g -> new AnswerResultDto(g.question().getId(), g.question().getText(), g.chosenOption(),
                        g.question().getCorrectOption(), g.correct(), g.question().getExplanation()))
                .toList();
        return new AttemptResultDto(attempt.getId(), graded.score(), graded.total(), results);
    }

    /** Incercarile mele; fara quizId, tot istoricul. Cele mai noi intai. */
    public List<AttemptDto> list(Long userId, Long quizId) {
        List<QuizAttempt> attempts = quizId == null
                ? quizAttemptRepository.findByUserIdOrderByFinishedAtDescIdDesc(userId)
                : quizAttemptRepository.findByUserIdAndQuizIdOrderByFinishedAtDescIdDesc(userId, quizId);
        return attempts.stream().map(AttemptDto::from).toList();
    }
}
