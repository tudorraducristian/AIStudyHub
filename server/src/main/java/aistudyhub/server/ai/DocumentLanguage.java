package aistudyhub.server.ai;

import java.util.Locale;
import java.util.Set;

/**
 * Limba documentului, ghicita inainte de cerere, ca prompt-ul sa o spuna pe nume: "scrie numai in engleza".
 * gemma3:4b nu urma sigur regula "scrie in limba documentului": la un manual in engleza, cu cererea
 * in romana, a scris quiz-ul in romana, apoi in poloneza.
 *
 * Numaram cuvintele uzuale din fiecare limba si literele cu diacritice romanesti; cistiga limba
 * cu mai multe. Fara niciun semn, limba ramane necunoscuta si prompt-ul revine la regula generala.
 */
enum DocumentLanguage {
    ROMANIAN("română"),
    ENGLISH("engleză"),
    UNKNOWN("limba în care e scris documentul");

    private static final Set<String> ROMANIAN_WORDS = Set.of(
            "și", "si", "sau", "este", "sînt", "sunt", "care", "pentru", "cu", "la", "din", "pe", "de",
            "un", "o", "ale", "unei", "unui", "fi", "se", "mai", "prin");
    private static final Set<String> ENGLISH_WORDS = Set.of(
            "the", "and", "or", "is", "are", "which", "for", "with", "to", "of", "on", "this", "that",
            "be", "by", "from", "it", "as", "an");
    private static final String ROMANIAN_LETTERS = "ăâîșțşţ";

    private final String inPrompt;

    DocumentLanguage(String inPrompt) {
        this.inPrompt = inPrompt;
    }

    /** Cum apare limba in prompt, dupa "numai în". */
    String inPrompt() {
        return inPrompt;
    }

    static DocumentLanguage of(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        int romanian = 0;
        int english = 0;
        for (String word : lower.split("[^\\p{L}]+")) {
            if (ROMANIAN_WORDS.contains(word)) {
                romanian++;
            } else if (ENGLISH_WORDS.contains(word)) {
                english++;
            }
        }
        for (int i = 0; i < lower.length(); i++) {
            if (ROMANIAN_LETTERS.indexOf(lower.charAt(i)) >= 0) {
                romanian++;
            }
        }
        if (romanian == 0 && english == 0) {
            return UNKNOWN;
        }
        return romanian > english ? ROMANIAN : ENGLISH;
    }
}
