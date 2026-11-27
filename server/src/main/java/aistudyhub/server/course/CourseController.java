package aistudyhub.server.course;

import aistudyhub.server.auth.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoint-urile CRUD 1-4. Controller-ul doar primeste si raspunde; regulile stau in CourseService. */
@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public List<CourseDto> list(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                @RequestParam(required = false) String search) {
        return courseService.list(userId, search);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDto create(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                            @Valid @RequestBody CourseRequest request) {
        return courseService.create(userId, request);
    }

    @PutMapping("/{id}")
    public CourseDto update(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                            @PathVariable Long id,
                            @Valid @RequestBody CourseRequest request) {
        return courseService.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @PathVariable Long id) {
        courseService.delete(userId, id);
    }
}
