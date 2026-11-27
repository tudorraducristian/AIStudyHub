package aistudyhub.android.net.dto;

/** Quiz-ul cu intrebarile, din GET /api/quizzes/{id}. Fara raspunsurile corecte (D17). Datele calendaristice sint String (D57). */
public class QuizDetail {
    public Long id;
    public String title;
    public String status;
    public java.util.List<Question> questions;
}
