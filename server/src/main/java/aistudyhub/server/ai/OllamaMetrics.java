package aistudyhub.server.ai;

/**
 * Cifrele ultimului raspuns Ollama: cati tokeni a citit (prompt-ul), cati a scris si cat a durat.
 * promptEvalCount langa num_ctx inseamna ca documentul n-a mai incaput pe "masa" modelului (D66).
 */
public record OllamaMetrics(int promptEvalCount, int evalCount, long totalDurationMs) {
}
