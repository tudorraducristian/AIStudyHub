package aistudyhub.android.net.dto;

/** Ce trimite login-ul: POST /api/auth/login. Datele calendaristice sint String (D57). */
public class LoginRequest {
    public String email;
    public String password;

    public LoginRequest() {
    }

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
