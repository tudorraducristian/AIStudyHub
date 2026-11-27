package aistudyhub.server.common;

/** Forma JSON a oricarei erori: {"status":404,"message":"Cursul nu există"}. */
public record ErrorResponse(int status, String message) {
}
