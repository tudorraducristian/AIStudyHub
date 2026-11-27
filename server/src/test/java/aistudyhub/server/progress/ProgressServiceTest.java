package aistudyhub.server.progress;

import aistudyhub.server.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProgressServiceTest {
    ProgressRepository repo = mock(ProgressRepository.class);
    ProgressService service = new ProgressService(repo);

    @Test void averageIsRoundedToOneDecimal() {
        when(repo.courseProgress(5L)).thenReturn(List.of(
                new CourseProgressDto(1L, "SCD", 3L, 66.6666),
                new CourseProgressDto(2L, "Baze de date", 0L, null)));

        List<CourseProgressDto> result = service.courses(5L);

        assertThat(result.get(0).averagePercent()).isEqualTo(66.7);
        assertThat(result.get(1).averagePercent()).isNull();
    }

    @Test void limitOutsideOneToFiftyGives400() {
        for (int limit : new int[] {0, 51}) {
            assertThatThrownBy(() -> service.weakQuestions(5L, limit))
                    .isInstanceOfSatisfying(ApiException.class, e -> {
                        assertThat(e.getStatus().value()).isEqualTo(400);
                        assertThat(e.getMessage()).isEqualTo("limit trebuie să fie între 1 și 50");
                    });
        }
    }

    @Test void limitBecomesTheFirstPage() {
        service.weakQuestions(5L, 10);
        verify(repo).weakQuestions(5L, PageRequest.of(0, 10));
    }
}
