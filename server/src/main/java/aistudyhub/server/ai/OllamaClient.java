package aistudyhub.server.ai;

import aistudyhub.server.config.AppProperties;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * AI-ul real: un model Ollama local, intrebat prin POST /api/chat (D36).
 * E al doilea aparat pentru aceeasi priza, AiClient: restul serverului nu stie ca s-a schimbat ceva.
 *
 * Fiecare cerere are un mesaj "system" cu instructiunile si un mesaj "user" cu documentul.
 * La quiz, "format" e o schema JSON, deci modelul e obligat sa raspunda in forma ceruta;
 * QuizValidator verifica apoi continutul, ca la AI-ul fals.
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")
public class OllamaClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);
    /** Modelul ramane incarcat 30 de minute dupa ultima cerere, ca pasii demo-ului sa nu-l reincarce. */
    private static final String KEEP_ALIVE = "30m";

    private static final Pattern SPACES = Pattern.compile("[ \\t\\x0B\\f\\u00A0]+");
    private static final Pattern SPACE_AROUND_NEWLINE = Pattern.compile(" ?\\r?\\n ?");
    private static final Pattern EMPTY_LINES = Pattern.compile("\\n{3,}");
    /** Acelasi semn (nu litera, nu cifra) de 4 ori sau mai mult: "____", "....", "----". */
    private static final Pattern REPEATED_SYMBOL =
            Pattern.compile("([^\\p{L}\\p{N}\\s])\\1{3,}");

    // Prompturile (spec §6.5), versiunea a treia, de dupa masurare (Task 4).
    //
    // Documentul sta primul, in mesajul "system", identic la rezumat, quiz si chat. Ollama tine minte
    // inceputul ultimei cereri, deci un document e citit o singura data: cererile urmatoare pe acelasi
    // document refolosesc citirea. Pe procesor, citirea e cea mai mare parte din timp.
    // Ce difera de la o cerere la alta sta dupa document, in mesajul "user".

    private static final String DOCUMENT_PROMPT = """
            Ești asistentul unui student. Mai jos e un document de curs.
            Reguli pentru tot ce scrii:
            - folosește doar informații din document, fără nimic din afara lui;
            - scrie numai în %s, limba documentului;
            - la o întrebare la care documentul nu are răspuns, spune clar că documentul nu conține răspunsul;
            - răspunde direct și la obiect, fără introducere de tipul „Iată…” și fără încheiere.

            Document:
            """;

    // Limba se spune pe nume (DocumentLanguage) si se repeta langa sarcina: cererea e in romana si vine
    // dupa document, iar gemma3 urma limba cererii sau inventa alta (la manualul in engleza, quiz-ul a
    // iesit in romana, apoi in poloneza). Pentru acelasi document limba e aceeasi, deci mesajul
    // "system" ramane identic si citirea se refoloseste.
    private static final String SUMMARY_TASK = """
            Scrie un rezumat al documentului: 5–8 idei esențiale, câte una pe rând, fiecare începând cu „- ”.
            Păstrează termenii tehnici așa cum apar în document.
            Scrie rezumatul numai în %s.
            Începe direct cu prima idee, fără nicio frază înainte.""";

    private static final String QUIZ_TASK = """
            Pregătește un test grilă din document, cu exact %d întrebări:
            - fiecare are patru variante, A, B, C și D, dintre care exact una e corectă;
            - întrebările verifică ideile importante, nu detalii fără rost;
            - variantele greșite sînt plauzibile, nu absurde;
            - explicația spune de ce varianta corectă e corectă, folosind documentul;
            - întrebările, variantele și explicațiile sînt scrise numai în %s.
            Răspunde doar cu JSON, în forma cerută.""";

    private final AppProperties.Ai settings;
    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private volatile OllamaMetrics lastMetrics;

    public OllamaClient(AppProperties appProperties, RestClient ollamaRestClient, JsonMapper jsonMapper) {
        this.settings = appProperties.ai();
        this.restClient = ollamaRestClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String summarize(String documentText) {
        String language = DocumentLanguage.of(documentText).inPrompt();
        List<OllamaChatRequest.Message> messages = List.of(document(documentText), user(SUMMARY_TASK.formatted(language)));
        return chat(messages, null, 0.3);
    }

    @Override
    public String answer(String documentText, List<ChatTurn> history, String question) {
        List<OllamaChatRequest.Message> messages = new ArrayList<>();
        messages.add(document(documentText));
        for (ChatTurn turn : history) {
            messages.add(turn.role() == ChatRole.USER ? user(turn.content()) : assistant(turn.content()));
        }
        messages.add(user(question));
        return chat(messages, null, 0.4);
    }

    @Override
    public List<GeneratedQuestion> generateQuiz(String documentText, int questionCount) {
        List<OllamaChatRequest.Message> messages = List.of(
                document(documentText),
                user(QUIZ_TASK.formatted(questionCount, DocumentLanguage.of(documentText).inPrompt())));
        String content = chat(messages, quizSchema(questionCount), 0.2);
        try {
            QuizPayload payload = jsonMapper.readValue(content, QuizPayload.class);
            return payload.questions() == null ? List.of() : payload.questions();
        } catch (JacksonException e) {
            throw new AiException("Quiz-ul primit nu e JSON valid", e);
        }
    }

    @Override
    public String modelName() {
        return settings.model();
    }

    /**
     * Strange "zgomotul" din textul extras din PDF: spatii multiple, randuri goale in sir si linii
     * de tipul "______". Pe documente reale, gemma3 incepea sa copieze aceste randuri si Ollama oprea
     * cererea cu "token repeat limit reached". In plus, sint mai putini tokeni de citit.
     */
    static String compact(String text) {
        String result = SPACES.matcher(text).replaceAll(" ");
        result = SPACE_AROUND_NEWLINE.matcher(result).replaceAll("\n");
        result = EMPTY_LINES.matcher(result).replaceAll("\n\n");
        result = REPEATED_SYMBOL.matcher(result).replaceAll("$1$1$1");
        return result.strip();
    }

    /** Cifrele ultimului raspuns, pentru log si pentru masurare (D64). */
    public OllamaMetrics lastMetrics() {
        return lastMetrics;
    }

    private String chat(List<OllamaChatRequest.Message> messages, Object format, double temperature) {
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("num_ctx", settings.numCtx());
        options.put("temperature", temperature);
        OllamaChatRequest request = new OllamaChatRequest(settings.model(), messages, false, format, options, KEEP_ALIVE);

        OllamaChatResponse response;
        try {
            response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(OllamaChatResponse.class);
        } catch (ResourceAccessException e) {
            throw new AiException("Ollama nu răspunde la " + settings.ollamaUrl(), e);
        } catch (RestClientResponseException e) {
            // Corpul erorii e {"error": "..."}; il pastram in mesaj, ca sa se vada cauza in log.
            throw new AiException("Ollama a răspuns cu eroare " + e.getStatusCode().value() + ": "
                    + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new AiException("Răspunsul Ollama nu se poate citi", e);
        }
        if (response == null || response.message() == null || response.message().content() == null) {
            throw new AiException("Ollama a trimis un răspuns gol");
        }
        remember(response);
        return response.message().content().trim();
    }

    private void remember(OllamaChatResponse response) {
        int prompt = response.promptEvalCount() == null ? 0 : response.promptEvalCount();
        int eval = response.evalCount() == null ? 0 : response.evalCount();
        long millis = response.totalDuration() == null ? 0 : response.totalDuration() / 1_000_000;
        lastMetrics = new OllamaMetrics(prompt, eval, millis);
        log.info("Ollama {}: {} tokeni cititi, {} scrisi, {} ms", settings.model(), prompt, eval, millis);
        if (prompt >= settings.numCtx()) {
            // D66: Ollama taie in tacere ce nu incape in context.
            log.warn("Prompt-ul a umplut contextul ({} tokeni din {}); Ollama a tăiat textul.", prompt, settings.numCtx());
        }
    }

    /** Schema JSON a quiz-ului: exact questionCount intrebari, fiecare cu toate cele 7 campuri. */
    private static Map<String, Object> quizSchema(int questionCount) {
        Map<String, Object> string = Map.of("type", "string");
        Map<String, Object> itemProperties = new LinkedHashMap<>();
        itemProperties.put("text", string);
        itemProperties.put("optionA", string);
        itemProperties.put("optionB", string);
        itemProperties.put("optionC", string);
        itemProperties.put("optionD", string);
        itemProperties.put("correctOption", Map.of("type", "string", "enum", List.of("A", "B", "C", "D")));
        itemProperties.put("explanation", string);

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", "object");
        item.put("properties", itemProperties);
        item.put("required", List.copyOf(itemProperties.keySet()));

        Map<String, Object> questions = new LinkedHashMap<>();
        questions.put("type", "array");
        questions.put("items", item);
        questions.put("minItems", questionCount);
        questions.put("maxItems", questionCount);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Map.of("questions", questions));
        schema.put("required", List.of("questions"));
        return schema;
    }

    /** Primul mesaj al oricarei cereri: regulile si documentul curatat, identic de fiecare data. */
    private static OllamaChatRequest.Message document(String documentText) {
        String language = DocumentLanguage.of(documentText).inPrompt();
        return new OllamaChatRequest.Message("system", DOCUMENT_PROMPT.formatted(language) + compact(documentText));
    }

    private static OllamaChatRequest.Message user(String content) {
        return new OllamaChatRequest.Message("user", content);
    }

    private static OllamaChatRequest.Message assistant(String content) {
        return new OllamaChatRequest.Message("assistant", content);
    }
}
