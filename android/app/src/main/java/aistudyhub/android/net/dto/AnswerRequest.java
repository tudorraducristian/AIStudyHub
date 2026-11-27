package aistudyhub.android.net.dto;

/** Un raspuns: varianta aleasa (A-D) sau null daca a fost sarita. Datele calendaristice sint String (D57). */
public class AnswerRequest {
    public Long questionId;
    public String chosenOption;
    public String answeredAt;

    public AnswerRequest() {
    }

    public AnswerRequest(Long questionId, String chosenOption, String answeredAt) {
        this.questionId = questionId;
        this.chosenOption = chosenOption;
        this.answeredAt = answeredAt;
    }
}
