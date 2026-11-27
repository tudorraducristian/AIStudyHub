package aistudyhub.server.progress;

import aistudyhub.server.common.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProgressService {
    private final ProgressRepository progressRepository;

    public ProgressService(ProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    /** Media rotunjita la o zecimala: 66.6666 devine 66.7. */
    public List<CourseProgressDto> courses(Long userId) {
        return progressRepository.courseProgress(userId).stream()
                .map(p -> new CourseProgressDto(p.courseId(), p.courseName(), p.attemptCount(),
                        p.averagePercent() == null ? null : Math.round(p.averagePercent() * 10) / 10.0))
                .toList();
    }

    public List<WeakQuestionDto> weakQuestions(Long userId, int limit) {
        if (limit < 1 || limit > 50) {
            throw ApiException.badRequest("limit trebuie să fie între 1 și 50");
        }
        return progressRepository.weakQuestions(userId, PageRequest.of(0, limit));
    }
}
