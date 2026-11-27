package aistudyhub.server.ai;

import aistudyhub.server.TestProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextLimiterTest {
    TextLimiter limiter = new TextLimiter(TestProperties.withMaxChars(20));

    @Test void shortTextIsUnchanged() {
        LimitedText result = limiter.limit("abc");
        assertThat(result).isEqualTo(new LimitedText("abc", 3));
        assertThat(result.truncated()).isFalse();
    }

    @Test void textExactlyAtLimitIsUnchanged() {
        String text = "abcdefghij klmnopqrs"; // 20 de caractere
        LimitedText result = limiter.limit(text);
        assertThat(result).isEqualTo(new LimitedText(text, 20));
        assertThat(result.truncated()).isFalse();
    }

    @Test void cutKeepsAWholeWordEndingAtTheLimit() {
        LimitedText result = limiter.limit("alfa beta gama delta epsilon");
        assertThat(result).isEqualTo(new LimitedText("alfa beta gama delta", 28));
        assertThat(result.truncated()).isTrue();
    }

    @Test void cutBacksOffToTheLastSpace() {
        LimitedText result = limiter.limit("alfa beta gama deltaepsilon");
        assertThat(result).isEqualTo(new LimitedText("alfa beta gama", 27));
    }

    @Test void textWithoutSpacesIsCutHard() {
        LimitedText result = limiter.limit("abcdefghijklmnopqrstuvwxyz");
        assertThat(result).isEqualTo(new LimitedText("abcdefghijklmnopqrst", 26));
    }
}
