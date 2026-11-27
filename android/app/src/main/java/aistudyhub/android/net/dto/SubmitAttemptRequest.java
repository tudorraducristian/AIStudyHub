package aistudyhub.android.net.dto;

/** Ce trimite telefonul la final: POST /api/quizzes/{id}/attempts. Datele calendaristice sint String (D57). */
public class SubmitAttemptRequest {
    public String startedAt;
    public java.util.List<AnswerRequest> answers;

    public SubmitAttemptRequest() {
    }

    public SubmitAttemptRequest(String startedAt, java.util.List<AnswerRequest> answers) {
        this.startedAt = startedAt;
        this.answers = answers;
    }
}
