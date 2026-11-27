package aistudyhub.server.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * Cererea POST /api/chat, cu numele campurilor asa cum le cere Ollama.
 * format lipseste din JSON cand e null: atunci modelul raspunde cu text liber.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OllamaChatRequest(String model, List<Message> messages, boolean stream, Object format,
                                Map<String, Object> options, @JsonProperty("keep_alive") String keepAlive) {

    /** Un mesaj: role e "system", "user" sau "assistant". */
    public record Message(String role, String content) {
    }
}
