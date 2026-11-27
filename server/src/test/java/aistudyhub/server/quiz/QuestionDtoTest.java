package aistudyhub.server.quiz;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionDtoTest {
    /** D17: baremul se vede abia dupa predare, deci fisa intrebarii nu are raspunsul corect si nici explicatia. */
    @Test void questionSentToTheClientHasNoAnswerKey() {
        assertThat(Arrays.stream(QuestionDto.class.getRecordComponents()).map(RecordComponent::getName))
                .containsExactly("id", "text", "optionA", "optionB", "optionC", "optionD");
    }
}
