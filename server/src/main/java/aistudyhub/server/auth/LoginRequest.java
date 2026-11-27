package aistudyhub.server.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Emailul e obligatoriu") String email,
        @NotBlank(message = "Parola e obligatorie") String password) {
}
