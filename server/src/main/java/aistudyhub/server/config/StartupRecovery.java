package aistudyhub.server.config;

import aistudyhub.server.document.DocumentRepository;
import aistudyhub.server.quiz.QuizRepository;
import aistudyhub.server.summary.SummaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * D25: daca serverul s-a oprit in timpul unei procesari, randul a ramas PROCESSING si nimeni nu-l mai termina.
 * La pornire, tot ce e PROCESSING trece pe FAILED, ca interfata sa nu arate „se proceseaza” la nesfarsit.
 */
@Component
public class StartupRecovery implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupRecovery.class);
    static final String MESSAGE = "Serverul s-a oprit în timpul procesării";

    private final DocumentRepository documentRepository;
    private final SummaryRepository summaryRepository;
    private final QuizRepository quizRepository;

    public StartupRecovery(DocumentRepository documentRepository, SummaryRepository summaryRepository,
                           QuizRepository quizRepository) {
        this.documentRepository = documentRepository;
        this.summaryRepository = summaryRepository;
        this.quizRepository = quizRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int documents = documentRepository.failProcessing(MESSAGE);
        int summaries = summaryRepository.failProcessing();
        int quizzes = quizRepository.failProcessing();
        log.info("La pornire: {} documente, {} rezumate si {} quiz-uri trecute pe FAILED", documents, summaries, quizzes);
    }
}
