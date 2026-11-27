package aistudyhub.server.auth;

import aistudyhub.server.user.User;

/** Ce vede clientul despre un cont: fara hash-ul parolei. */
public record UserDto(Long id, String email, String displayName) {
    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getDisplayName());
    }
}
