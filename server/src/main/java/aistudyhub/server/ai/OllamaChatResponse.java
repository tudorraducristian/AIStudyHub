package aistudyhub.server.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Raspunsul /api/chat cu stream=false: mesajul si cifrele, cu total_duration in nanosecunde. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OllamaChatResponse(OllamaChatRequest.Message message, boolean done,
                                 @JsonProperty("prompt_eval_count") Integer promptEvalCount,
                                 @JsonProperty("eval_count") Integer evalCount,
                                 @JsonProperty("total_duration") Long totalDuration) {
}
