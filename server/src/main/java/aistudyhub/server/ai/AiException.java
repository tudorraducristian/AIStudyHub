package aistudyhub.server.ai;

/** AI-ul n-a putut raspunde: model oprit, timeout, JSON care nu se poate citi sau, la AI-ul fals, esecul simulat. */
public class AiException extends RuntimeException {
    public AiException(String message) {
        super(message);
    }

    public AiException(String message, Throwable cause) {
        super(message, cause);
    }
}
