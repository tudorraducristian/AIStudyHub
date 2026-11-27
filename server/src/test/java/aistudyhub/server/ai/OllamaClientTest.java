package aistudyhub.server.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import aistudyhub.server.TestProperties;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.RequestMatcher;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Forma cererilor spre Ollama si citirea raspunsurilor, fara Ollama: serverul e simulat. */
class OllamaClientTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://ollama.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final JsonMapper json = JsonMapper.builder().build();
    private final OllamaClient client = new OllamaClient(TestProperties.withModel("gemma3:4b"), builder.build(), json);

    /** Raspunsul Ollama, cu prompt_eval_count 900, eval_count 120 si 5 secunde in total. */
    private String reply(String content) {
        return "{\"message\":{\"role\":\"assistant\",\"content\":" + json.writeValueAsString(content)
                + "},\"done\":true,\"prompt_eval_count\":900,\"eval_count\":120,\"total_duration\":5000000000}";
    }

    private static String question(String n, String correct) {
        return "{\"text\":\"Intrebarea " + n + "\",\"optionA\":\"a\",\"optionB\":\"b\",\"optionC\":\"c\",\"optionD\":\"d\","
                + "\"correctOption\":\"" + correct + "\",\"explanation\":\"Explicatia " + n + "\"}";
    }

    @Test
    void summaryRequestHasModelNoStreamNumCtxAndKeepAlive() {
        server.expect(requestTo("http://ollama.test/api/chat")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.model").value("gemma3:4b"))
                .andExpect(jsonPath("$.stream").value(false))
                .andExpect(jsonPath("$.options.num_ctx").value(8192))
                .andExpect(jsonPath("$.keep_alive").value("30m"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("Textul cursului")))
                .andExpect(jsonPath("$.messages[1].content").value(containsString("rezumat")))
                .andExpect(jsonPath("$.format").doesNotExist())
                .andRespond(withSuccess(reply("Rezumat"), MediaType.APPLICATION_JSON));

        assertThat(client.summarize("Textul cursului")).isEqualTo("Rezumat");
        assertThat(client.lastMetrics()).isEqualTo(new OllamaMetrics(900, 120, 5000));
        server.verify();
    }

    @Test
    void quizRequestSendsSchemaWithExactCount() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.format.properties.questions.minItems").value(5))
                .andExpect(jsonPath("$.format.properties.questions.maxItems").value(5))
                .andExpect(jsonPath("$.format.properties.questions.items.properties.correctOption['enum']")
                        .value(contains("A", "B", "C", "D")))
                .andExpect(jsonPath("$.format.properties.questions.items.required.length()").value(7))
                .andRespond(withSuccess(reply("{\"questions\":[" + question("1", "A") + "]}"),
                        MediaType.APPLICATION_JSON));

        client.generateQuiz("Text", 5);
        server.verify();
    }

    @Test
    void quizJsonIsParsedIntoQuestions() {
        String content = "{\"questions\":[" + question("1", "B") + "," + question("2", "D") + "]}";
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withSuccess(reply(content), MediaType.APPLICATION_JSON));

        List<GeneratedQuestion> questions = client.generateQuiz("Text", 2);

        assertThat(questions).containsExactly(
                new GeneratedQuestion("Intrebarea 1", "a", "b", "c", "d", "B", "Explicatia 1"),
                new GeneratedQuestion("Intrebarea 2", "a", "b", "c", "d", "D", "Explicatia 2"));
    }

    @Test
    void invalidQuizJsonBecomesAiException() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withSuccess(reply("nu e json"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.generateQuiz("Text", 5))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("JSON");
    }

    @Test
    void chatHistoryMapsRolesInOrder() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("Documentul de test")))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[1].content").value("a"))
                .andExpect(jsonPath("$.messages[2].role").value("assistant"))
                .andExpect(jsonPath("$.messages[2].content").value("b"))
                .andExpect(jsonPath("$.messages[3].role").value("user"))
                .andExpect(jsonPath("$.messages[3].content").value("c"))
                .andExpect(jsonPath("$.messages.length()").value(4))
                .andRespond(withSuccess(reply("Raspuns"), MediaType.APPLICATION_JSON));

        String answer = client.answer("Documentul de test",
                List.of(new ChatTurn(ChatRole.USER, "a"), new ChatTurn(ChatRole.AI, "b")), "c");

        assertThat(answer).isEqualTo("Raspuns");
        server.verify();
    }

    @Test
    void serverErrorBecomesAiException() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withServerError().body("{\"error\":\"model runner has unexpectedly stopped\"}"));

        assertThatThrownBy(() -> client.summarize("Text"))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("Ollama a răspuns cu eroare 500")
                .hasMessageContaining("model runner has unexpectedly stopped");
    }

    @Test
    void unreachableOllamaBecomesAiException() {
        server.expect(requestTo("http://ollama.test/api/chat")).andRespond(withException(new IOException("refused")));

        assertThatThrownBy(() -> client.summarize("Text"))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("Ollama nu răspunde");
    }

    /**
     * Textul extras din PDF-uri reale are zeci de randuri goale si linii de "____".
     * Modelul incepe sa le copieze si ramane blocat ("token repeat limit reached"), deci se curata inainte.
     */
    @Test
    void noisyPdfTextIsCompactedBeforeSending() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("Document:\nTitlu\n\nText___ final")))
                .andRespond(withSuccess(reply("Rezumat"), MediaType.APPLICATION_JSON));

        client.summarize("Titlu \n \n \n \n   Text____________ final");
        server.verify();
    }

    /**
     * Ollama tine minte inceputul ultimei cereri. Daca documentul sta primul, identic la rezumat, quiz
     * si chat, il citeste o singura data pe document; urmatoarele cereri refolosesc citirea.
     */
    @Test
    void documentComesFirstAndIsTheSameForSummaryQuizAndChat() {
        List<String> systems = new ArrayList<>();
        RequestMatcher captureSystem = request -> systems.add(
                json.readTree(((MockClientHttpRequest) request).getBodyAsString())
                        .get("messages").get(0).get("content").asString());
        server.expect(requestTo("http://ollama.test/api/chat")).andExpect(captureSystem)
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andRespond(withSuccess(reply("Rezumat"), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ollama.test/api/chat")).andExpect(captureSystem)
                .andRespond(withSuccess(reply("{\"questions\":[" + question("1", "A") + "]}"), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ollama.test/api/chat")).andExpect(captureSystem)
                .andRespond(withSuccess(reply("Raspuns"), MediaType.APPLICATION_JSON));

        client.summarize("Acelasi document");
        client.generateQuiz("Acelasi document", 1);
        client.answer("Acelasi document", List.of(), "Ce scrie?");

        assertThat(systems).hasSize(3);
        assertThat(systems.get(0)).contains("Acelasi document");
        assertThat(systems.get(1)).isEqualTo(systems.get(0));
        assertThat(systems.get(2)).isEqualTo(systems.get(0));
        server.verify();
    }

    @Test
    void englishDocumentNamesTheLanguageInRulesAndTasks() {
        String document = "This manual describes the installation of the system and the connection of the cables.";
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("numai în engleză")))
                .andExpect(jsonPath("$.messages[1].content").value(containsString("numai în engleză")))
                .andRespond(withSuccess(reply("Summary"), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("numai în engleză")))
                .andExpect(jsonPath("$.messages[1].content").value(containsString("numai în engleză")))
                .andRespond(withSuccess(reply("{\"questions\":[" + question("1", "A") + "]}"), MediaType.APPLICATION_JSON));

        client.summarize(document);
        client.generateQuiz(document, 1);
        server.verify();
    }

    @Test
    void romanianDocumentNamesRomanian() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andExpect(jsonPath("$.messages[0].content").value(containsString("numai în română")))
                .andExpect(jsonPath("$.messages[1].content").value(containsString("numai în română")))
                .andRespond(withSuccess(reply("Rezumat"), MediaType.APPLICATION_JSON));

        client.summarize("Aplicația este scrisă în C# și are o metodă Main care se execută la pornire.");
        server.verify();
    }

    @Test
    void modelNameIsTheConfiguredOne() {
        assertThat(client.modelName()).isEqualTo("gemma3:4b");
    }
}
