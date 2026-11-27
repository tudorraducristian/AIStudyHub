package aistudyhub.server;

import aistudyhub.server.ai.ChatRole;
import aistudyhub.server.attempt.AttemptAnswer;
import aistudyhub.server.attempt.QuizAttempt;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.conversation.ChatMessage;
import aistudyhub.server.conversation.Conversation;
import aistudyhub.server.course.Course;
import aistudyhub.server.document.Document;
import aistudyhub.server.notification.Notification;
import aistudyhub.server.notification.NotificationType;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.summary.Summary;
import aistudyhub.server.user.User;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;

/** Randuri adevarate in baza H2 a testelor @DataJpaTest. Fiecare metoda persista si intoarce entitatea. */
public class TestData {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 2, 10, 0);
    private final TestEntityManager em;

    public TestData(TestEntityManager em) {
        this.em = em;
    }

    public User user(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("$2a$10$" + "x".repeat(53));
        user.setDisplayName(email.substring(0, email.indexOf('@')));
        user.setCreatedAt(NOW);
        return em.persist(user);
    }

    public Course course(User user, String name) {
        Course course = new Course();
        course.setUser(user);
        course.setName(name);
        course.setCreatedAt(NOW);
        return em.persist(course);
    }

    public Document document(Course course, ProcessingStatus status) {
        Document document = new Document();
        document.setCourse(course);
        document.setTitle("Document");
        document.setOriginalFilename("document.pdf");
        document.setStoredPath(java.util.UUID.randomUUID() + ".pdf");
        document.setStatus(status);
        document.setExtractedText(status == ProcessingStatus.READY ? "Text extras" : null);
        document.setUploadedAt(NOW);
        return em.persist(document);
    }

    public Summary summary(Document document, ProcessingStatus status) {
        Summary summary = new Summary();
        summary.setDocument(document);
        summary.setStatus(status);
        summary.setContent(status == ProcessingStatus.READY ? "Rezumat" : null);
        summary.setCreatedAt(NOW);
        return em.persist(summary);
    }

    public Conversation conversation(User user, Document document) {
        Conversation conversation = new Conversation();
        conversation.setUser(user);
        conversation.setDocument(document);
        conversation.setTitle("Conversație");
        conversation.setCreatedAt(NOW);
        return em.persist(conversation);
    }

    public ChatMessage message(Conversation conversation) {
        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setRole(ChatRole.USER);
        message.setContent("Întrebare");
        message.setCreatedAt(NOW);
        return em.persist(message);
    }

    public Quiz quiz(Document document, String title, ProcessingStatus status) {
        Quiz quiz = new Quiz();
        quiz.setDocument(document);
        quiz.setTitle(title);
        quiz.setStatus(status);
        quiz.setCreatedAt(NOW);
        return em.persist(quiz);
    }

    public Question question(Quiz quiz, String correct) {
        Question question = new Question();
        question.setQuiz(quiz);
        question.setText("Întrebare");
        question.setOptionA("A");
        question.setOptionB("B");
        question.setOptionC("C");
        question.setOptionD("D");
        question.setCorrectOption(correct);
        question.setExplanation("Explicație");
        return em.persist(question);
    }

    public QuizAttempt attempt(Quiz quiz, User user, int score, int total) {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(user);
        attempt.setScore(score);
        attempt.setTotalQuestions(total);
        attempt.setStartedAt(NOW);
        attempt.setFinishedAt(NOW);
        return em.persist(attempt);
    }

    public AttemptAnswer answer(QuizAttempt attempt, Question question, boolean correct) {
        AttemptAnswer answer = new AttemptAnswer();
        answer.setAttempt(attempt);
        answer.setQuestion(question);
        answer.setChosenOption(correct ? question.getCorrectOption() : "D");
        answer.setCorrect(correct);
        answer.setAnsweredAt(NOW);
        return em.persist(answer);
    }

    public Notification notification(User user) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(NotificationType.DOCUMENT_READY);
        notification.setMessage("Documentul e gata.");
        notification.setRead(false);
        notification.setCreatedAt(NOW);
        return em.persist(notification);
    }
}
