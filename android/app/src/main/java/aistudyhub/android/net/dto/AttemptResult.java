package aistudyhub.android.net.dto;

/** Rezultatul trimiterii, cu baremul. Datele calendaristice sint String (D57). */
public class AttemptResult {
    public Long attemptId;
    public int score;
    public int totalQuestions;
    public java.util.List<AnswerResult> answers;
}
