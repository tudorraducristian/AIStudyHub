package aistudyhub.server.ai;

/** Un mesaj din istoricul conversatiei, trimis AI-ului ca sa stie despre ce s-a vorbit. */
public record ChatTurn(ChatRole role, String content) {
}
