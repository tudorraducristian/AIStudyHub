package aistudyhub.server.attempt;

import aistudyhub.server.quiz.Question;

import java.time.LocalDateTime;

public record GradedAnswer(Question question, String chosenOption, boolean correct, LocalDateTime answeredAt) {
}
