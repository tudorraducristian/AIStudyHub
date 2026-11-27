package aistudyhub.server.ai;

/** Textul pe care il vede AI-ul si lungimea textului intreg: „AI-ul a vazut primele X din Y caractere”. */
public record LimitedText(String text, int originalLength) {
    public boolean truncated() {
        return text.length() < originalLength;
    }
}
