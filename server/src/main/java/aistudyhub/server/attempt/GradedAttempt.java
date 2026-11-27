package aistudyhub.server.attempt;

import java.util.List;

public record GradedAttempt(int score, int total, List<GradedAnswer> answers) {
}
