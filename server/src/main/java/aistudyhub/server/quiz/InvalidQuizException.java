package aistudyhub.server.quiz;

/** Ce a trimis AI-ul nu e un quiz bun. Prima data duce la o reincercare, a doua oara la FAILED. */
public class InvalidQuizException extends RuntimeException {
    public InvalidQuizException(String message) {
        super(message);
    }
}
