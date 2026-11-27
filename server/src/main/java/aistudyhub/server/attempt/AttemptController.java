package aistudyhub.server.attempt;

import aistudyhub.server.auth.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Complex 5 (trimite incercarea, primeste corectura) si CRUD 16 (istoricul incercarilor). */
@RestController
public class AttemptController {
    private final AttemptService attemptService;

    public AttemptController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/api/quizzes/{quizId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResultDto submit(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long quizId,
                                   @Valid @RequestBody SubmitAttemptRequest request) {
        return attemptService.submit(userId, quizId, request);
    }

    @GetMapping("/api/attempts")
    public List<AttemptDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                 @RequestParam(required = false) Long quizId) {
        return attemptService.list(userId, quizId);
    }
}
