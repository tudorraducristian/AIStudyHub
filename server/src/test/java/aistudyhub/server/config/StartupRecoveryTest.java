package aistudyhub.server.config;

import aistudyhub.server.TestData;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.course.Course;
import aistudyhub.server.document.Document;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.summary.Summary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(StartupRecovery.class)
class StartupRecoveryTest {
    @Autowired TestEntityManager em;
    @Autowired StartupRecovery recovery;

    @Test void processingRowsBecomeFailed() {
        TestData data = new TestData(em);
        Course course = data.course(data.user("ana@test.ro"), "SCD");
        Document stuck = data.document(course, ProcessingStatus.PROCESSING);
        Document ready = data.document(course, ProcessingStatus.READY);
        Summary summary = data.summary(ready, ProcessingStatus.PROCESSING);
        Quiz quiz = data.quiz(ready, "Quiz", ProcessingStatus.PROCESSING);
        em.flush();
        em.clear();

        recovery.run(null);
        em.flush();
        em.clear();

        Document stuckAfter = em.find(Document.class, stuck.getId());
        assertThat(stuckAfter.getStatus()).isEqualTo(ProcessingStatus.FAILED);
        assertThat(stuckAfter.getErrorMessage()).isEqualTo("Serverul s-a oprit în timpul procesării");
        assertThat(em.find(Document.class, ready.getId()).getStatus()).isEqualTo(ProcessingStatus.READY);
        assertThat(em.find(Summary.class, summary.getId()).getStatus()).isEqualTo(ProcessingStatus.FAILED);
        assertThat(em.find(Quiz.class, quiz.getId()).getStatus()).isEqualTo(ProcessingStatus.FAILED);
    }
}
