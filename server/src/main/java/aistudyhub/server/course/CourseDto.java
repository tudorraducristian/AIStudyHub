package aistudyhub.server.course;

import java.time.LocalDateTime;

/** Fisa cursului data clientului: fara utilizator, deci fara hash-ul parolei si fara bucle. */
public record CourseDto(Long id, String name, String description, LocalDateTime createdAt) {
    public static CourseDto from(Course course) {
        return new CourseDto(course.getId(), course.getName(), course.getDescription(), course.getCreatedAt());
    }
}
