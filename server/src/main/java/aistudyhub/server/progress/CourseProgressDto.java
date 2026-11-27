package aistudyhub.server.progress;

/** Media pe un curs: cate incercari si procentul mediu. Fara incercari, media e null. */
public record CourseProgressDto(Long courseId, String courseName, Long attemptCount, Double averagePercent) {
}
