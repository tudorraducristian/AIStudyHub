package aistudyhub.server.quiz;

/** Intrebarea asa cum o vede clientul inainte de predare: fara raspunsul corect si fara explicatie (D17). */
public record QuestionDto(Long id, String text, String optionA, String optionB, String optionC, String optionD) {
    public static QuestionDto from(Question q) {
        return new QuestionDto(q.getId(), q.getText(), q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD());
    }
}
