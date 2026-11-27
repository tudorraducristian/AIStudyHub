package aistudyhub.server.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Ce trimite clientul la POST si PUT. @Valid din controller verifica adnotarile inainte de service. */
public record CourseRequest(
        @NotBlank(message = "Numele e obligatoriu")
        @Size(max = 100, message = "Numele poate avea cel mult 100 de caractere")
        String name,
        @Size(max = 500, message = "Descrierea poate avea cel mult 500 de caractere")
        String description) {
}
