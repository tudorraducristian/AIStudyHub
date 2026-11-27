package aistudyhub.android.net.dto;

/** Un quiz din lista GET /api/quizzes. Datele calendaristice sint String (D57). */
public class QuizItem {
    public Long id;
    public Long documentId;
    public String documentTitle;
    public String title;
    public String status;
    public long questionCount;
    public String createdAt;
}
