package aistudyhub.server.ai;

import aistudyhub.server.config.AppProperties;
import org.springframework.stereotype.Component;

/**
 * Taie textul documentului la app.ai.max-chars (D7), ca sa incapa in contextul modelului.
 * Taietura cade la ultimul spatiu dinaintea limitei, nu in mijlocul unui cuvant.
 */
@Component
public class TextLimiter {
    private final AppProperties appProperties;

    public TextLimiter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public LimitedText limit(String text) {
        int maxChars = appProperties.ai().maxChars();
        if (text.length() <= maxChars) {
            return new LimitedText(text, text.length());
        }
        String prefix = text.substring(0, maxChars);
        boolean cutsAWord = !Character.isWhitespace(text.charAt(maxChars));
        int lastSpace = lastWhitespace(prefix);
        if (cutsAWord && lastSpace > 0) {
            prefix = prefix.substring(0, lastSpace);
        }
        return new LimitedText(prefix.stripTrailing(), text.length());
    }

    private static int lastWhitespace(String text) {
        for (int i = text.length() - 1; i >= 0; i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}
