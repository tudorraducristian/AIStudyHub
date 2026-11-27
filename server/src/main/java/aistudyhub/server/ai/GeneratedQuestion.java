package aistudyhub.server.ai;

/** O intrebare asa cum vine de la AI, inainte de QuizValidator. correctOption e "A", "B", "C" sau "D". */
public record GeneratedQuestion(String text, String optionA, String optionB, String optionC, String optionD,
                                String correctOption, String explanation) {
}
