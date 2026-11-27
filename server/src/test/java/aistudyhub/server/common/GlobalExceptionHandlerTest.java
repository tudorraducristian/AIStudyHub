package aistudyhub.server.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test void apiExceptionKeepsStatusAndMessage() {
        ResponseEntity<ErrorResponse> r = handler.handleApi(ApiException.notFound("Cursul nu există"));
        assertThat(r.getStatusCode().value()).isEqualTo(404);
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(404, "Cursul nu există"));
    }

    @Test void tooLargeUploadGives413() {
        ResponseEntity<ErrorResponse> r = handler.handleTooLarge(new MaxUploadSizeExceededException(20L * 1024 * 1024));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(413, "Fișierul depășește 20 MB"));
    }

    @Test void unexpectedErrorHidesDetails() {
        ResponseEntity<ErrorResponse> r = handler.handleUnexpected(new IllegalStateException("secret"));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(500, "Eroare neașteptată"));
    }

    @Test void unknownAddressKeeps404() {
        ResponseEntity<ErrorResponse> r = handler.handleUnexpected(new NoResourceFoundException(HttpMethod.GET, "/api/nimic", "api/nimic"));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(404, "Adresa nu există"));
    }

    @Test void wrongMethodKeeps405() {
        ResponseEntity<ErrorResponse> r = handler.handleUnexpected(new HttpRequestMethodNotSupportedException("PATCH"));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(405, "Metoda nu e permisă la adresa asta"));
    }
}
