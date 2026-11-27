package aistudyhub.server;

import aistudyhub.server.ai.ChatRole;
import aistudyhub.server.common.ProcessingStatus;
import aistudyhub.server.conversation.ChatMessage;
import aistudyhub.server.conversation.Conversation;
import aistudyhub.server.course.Course;
import aistudyhub.server.document.Document;
import aistudyhub.server.quiz.Question;
import aistudyhub.server.quiz.Quiz;
import aistudyhub.server.summary.Summary;
import aistudyhub.server.user.User;

import java.time.LocalDateTime;

/** Obiecte gata facute pentru teste. */
public final class Fixtures {
    private Fixtures() {
    }

    public static User user(Long id) {
        User user = new User();
        user.setId(id);
        user.setEmail("u" + id + "@test.ro");
        user.setDisplayName("User " + id);
        user.setPasswordHash("hash");
        user.setCreatedAt(LocalDateTime.of(2026, 11, 1, 12, 0));
        return user;
    }

    public static Course course(Long id, User user) {
        Course course = new Course();
        course.setId(id);
        course.setUser(user);
        course.setName("Curs " + id);
        course.setCreatedAt(LocalDateTime.of(2026, 11, 1, 12, 0));
        return course;
    }

    public static Document document(Long id, Course course, String title, ProcessingStatus status, String text) {
        Document document = new Document();
        document.setId(id);
        document.setCourse(course);
        document.setTitle(title);
        document.setOriginalFilename(title + ".pdf");
        document.setStoredPath("doc-" + id + ".pdf");
        document.setStatus(status);
        document.setExtractedText(text);
        document.setPageCount(text == null ? null : 1);
        document.setUploadedAt(LocalDateTime.of(2026, 11, 1, 12, 0));
        return document;
    }

    public static Summary summary(Long id, Document document) {
        Summary summary = new Summary();
        summary.setId(id);
        summary.setDocument(document);
        summary.setStatus(ProcessingStatus.PROCESSING);
        summary.setCreatedAt(LocalDateTime.of(2026, 11, 2, 10, 0));
        return summary;
    }

    public static Conversation conversation(Long id, User user, Document document) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setUser(user);
        conversation.setDocument(document);
        conversation.setTitle("Conversație " + id);
        conversation.setCreatedAt(LocalDateTime.of(2026, 11, 2, 10, 0));
        return conversation;
    }

    public static ChatMessage message(Long id, Conversation conversation, ChatRole role, String content) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setConversation(conversation);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.of(2026, 11, 2, 10, 0).plusMinutes(id));
        return message;
    }

    public static Quiz quiz(Long id, Document document, String title, ProcessingStatus status) {
        Quiz quiz = new Quiz();
        quiz.setId(id);
        quiz.setDocument(document);
        quiz.setTitle(title);
        quiz.setStatus(status);
        quiz.setCreatedAt(LocalDateTime.of(2026, 11, 2, 10, 0));
        return quiz;
    }

    public static Question question(Long id, Quiz quiz, String correct) {
        Question question = new Question();
        question.setId(id);
        question.setQuiz(quiz);
        question.setText("Întrebarea " + id);
        question.setOptionA("Varianta A");
        question.setOptionB("Varianta B");
        question.setOptionC("Varianta C");
        question.setOptionD("Varianta D");
        question.setCorrectOption(correct);
        question.setExplanation("Răspunsul corect e " + correct + ".");
        return question;
    }
}
