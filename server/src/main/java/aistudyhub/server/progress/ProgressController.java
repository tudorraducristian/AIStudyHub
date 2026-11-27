package aistudyhub.server.progress;

import aistudyhub.server.auth.AuthInterceptor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Complex 6 si 7, cele doua cu query custom. */
@RestController
@RequestMapping("/api/progress")
public class ProgressController {
    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/courses")
    public List<CourseProgressDto> courses(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        return progressService.courses(userId);
    }

    @GetMapping("/weak-questions")
    public List<WeakQuestionDto> weakQuestions(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                               @RequestParam(defaultValue = "10") int limit) {
        return progressService.weakQuestions(userId, limit);
    }
}
