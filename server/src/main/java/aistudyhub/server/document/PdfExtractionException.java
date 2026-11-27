package aistudyhub.server.document;

/** PDF-ul nu are text de citit. Mesajul ajunge la utilizator: „PDF-ul pare scanat” si celelalte. */
public class PdfExtractionException extends RuntimeException {
    public PdfExtractionException(String message) {
        super(message);
    }

    public PdfExtractionException(String message, Throwable cause) {
        super(message, cause);
    }
}
