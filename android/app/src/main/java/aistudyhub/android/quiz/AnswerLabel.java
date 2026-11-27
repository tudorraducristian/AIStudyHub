package aistudyhub.android.quiz;

/** Eticheta din fata unui rand de corectura: verdictul si in cuvinte, nu doar in culoare. */
public final class AnswerLabel {

    private AnswerLabel() {
    }

    public static String of(boolean correct) {
        return correct ? "✓ Corect" : "✗ Greșit";
    }
}
