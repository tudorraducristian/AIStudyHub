package aistudyhub.server.quiz;

import aistudyhub.server.ai.AiClient;
import aistudyhub.server.ai.AiException;
import aistudyhub.server.ai.GeneratedQuestion;
import aistudyhub.server.ai.TextLimiter;
import aistudyhub.server.notification.NotificationService;
import aistudyhub.server.notification.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Generarea quiz-ului in fundal: cere AI-ului, verifica, salveaza. Un quiz invalid sau o eroare a AI-ului
 * primeste o singura reincercare; a doua oara quiz-ul trece pe FAILED.
 */
@Component
public class QuizWorker {
    private static final Logger log = LoggerFactory.getLogger(QuizWorker.class);
    private static final int TRIES = 2;

    private final QuizRepository quizRepository;
    private final AiClient aiClient;
    private final TextLimiter textLimiter;
    private final QuizValidator quizValidator;
    private final QuizService quizService;
    private final NotificationService notificationService;

    public QuizWorker(QuizRepository quizRepository, AiClient aiClient, TextLimiter textLimiter,
                      QuizValidator quizValidator, QuizService quizService, NotificationService notificationService) {
        this.quizRepository = quizRepository;
        this.aiClient = aiClient;
        this.textLimiter = textLimiter;
        this.quizValidator = quizValidator;
        this.quizService = quizService;
        this.notificationService = notificationService;
    }

    @Async
    public void generate(Long quizId, int questionCount) {
        Optional<Quiz> found = quizRepository.findById(quizId);
        if (found.isEmpty()) {
            return;
        }
        Quiz quiz = found.get();
        try {
            String text = textLimiter.limit(quiz.getDocument().getExtractedText()).text();
            for (int attempt = 1; attempt <= TRIES; attempt++) {
                List<GeneratedQuestion> questions;
                try {
                    questions = quizValidator.validate(aiClient.generateQuiz(text, questionCount), questionCount);
                } catch (InvalidQuizException | AiException e) {
                    log.info("Quiz-ul {}, incercarea {}: {}", quizId, attempt, e.getMessage());
                    continue;
                }
                quizService.completeGeneration(quizId, questions);
                notificationService.notify(userId(quiz), NotificationType.QUIZ_READY,
                        "Quiz-ul „" + quiz.getTitle() + "” e gata.", data(quiz));
                return;
            }
        } catch (Exception e) {
            log.error("Quiz-ul {} n-a putut fi generat", quizId, e);
        }
        markFailed(quiz);
    }

    private void markFailed(Quiz quiz) {
        try {
            quizService.markFailed(quiz.getId());
        } catch (Exception e) {
            log.warn("Quiz-ul {} nu a putut fi marcat FAILED", quiz.getId(), e);
            return;
        }
        notificationService.notify(userId(quiz), NotificationType.QUIZ_FAILED,
                "Quiz-ul „" + quiz.getTitle() + "” n-a putut fi generat.", data(quiz));
    }

    private static Long userId(Quiz quiz) {
        return quiz.getDocument().getCourse().getUser().getId();
    }

    private static Map<String, Object> data(Quiz quiz) {
        return Map.of("documentId", quiz.getDocument().getId(), "quizId", quiz.getId());
    }
}
