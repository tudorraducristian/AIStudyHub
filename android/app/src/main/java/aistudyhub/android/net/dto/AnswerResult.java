package aistudyhub.android.net.dto;

/** O intrebare din barem. Datele calendaristice sint String (D57). */
public class AnswerResult {
    public Long questionId;
    public String text;
    public String chosenOption;
    public String correctOption;
    public boolean correct;
    public String explanation;
}
