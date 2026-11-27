package aistudyhub.server.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Emailul e obligatoriu")
        @Email(message = "Emailul nu e valid")
        String email,
        @NotBlank(message = "Parola e obligatorie")
        @Size(min = 8, max = 72, message = "Parola trebuie să aibă între 8 și 72 de caractere")
        String password,
        @NotBlank(message = "Numele e obligatoriu")
        @Size(max = 50, message = "Numele poate avea cel mult 50 de caractere")
        String displayName) {
}
