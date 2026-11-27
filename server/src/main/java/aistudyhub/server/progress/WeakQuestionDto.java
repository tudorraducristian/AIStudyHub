package aistudyhub.server.progress;

/** O intrebare la care utilizatorul a gresit: de cate ori a raspuns si de cate ori a gresit. */
public record WeakQuestionDto(Long questionId, String questionText, Long quizId, String quizTitle,
                              Long timesAnswered, Long timesWrong) {
}
