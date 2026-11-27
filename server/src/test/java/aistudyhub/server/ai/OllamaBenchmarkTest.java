package aistudyhub.server.ai;

import aistudyhub.server.config.AppProperties;
import aistudyhub.server.document.ExtractedPdf;
import aistudyhub.server.document.PdfTextExtractor;
import aistudyhub.server.quiz.QuizValidator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import tools.jackson.databind.json.JsonMapper;

/**
 * Masurarea modelelor (D64), prin codul real: PdfTextExtractor, TextLimiter, OllamaClient si QuizValidator.
 * Ruleaza doar la cerere:
 *   ./mvnw -q test -Dtest=OllamaBenchmarkTest -Dbenchmark=true -Dbenchmark.model=gemma3:4b
 * Optional: -Dbenchmark.maxChars=8000 -Dbenchmark.numCtx=16384 -Dbenchmark.only=abs,console.
 * Pentru fiecare PDF din ../docs/pdf-curs/: 1 rezumat, 5 quiz-uri de cate 5 intrebari si 1 intrebare de chat.
 * Rezultatele: un rand pe PDF in ../docs/masurare-ai.md si textele in ../docs/masurare-ai/.
 */
@EnabledIfSystemProperty(named = "benchmark", matches = "true")
class OllamaBenchmarkTest {

    private static final Path PDFS = Path.of("..", "docs", "pdf-curs");
    private static final Path TABLE = Path.of("..", "docs", "masurare-ai.md");
    private static final Path OUTPUTS = Path.of("..", "docs", "masurare-ai");
    private static final int QUIZZES = 5;
    private static final int QUESTIONS = 5;
    /** Pe procesor, un quiz pe 4B poate dura minute; masurarea nu trebuie sa se opreasca la timeout. */
    private static final int BENCHMARK_TIMEOUT_SECONDS = 1200;

    private static final String TABLE_HEADER = """
            # Măsurarea modelelor AI

            Rezultatele `OllamaBenchmarkTest` (D64), pe laptopul lui Tudor: Intel i7-1355U, 32 GB RAM,
            fără placă video NVIDIA, deci modelele rulează pe procesor. Timpii sînt de la cerere la
            răspuns, în secunde. „Valide” înseamnă quiz-uri de 5 întrebări care trec de `QuizValidator`
            din prima, fără reîncercare. Pragurile (D63): quiz valid în cel puțin 4 din 5, quiz în cel
            mult 90 s, rezumat în cel mult 60 s.

            | Model | PDF | Caractere trimise / total | Max prompt_eval_count | num_ctx | Rezumat (s) | Quiz mediu (s) | Valide din 5 | Chat (s) |
            |---|---|---|---|---|---|---|---|---|
            """;

    @Test
    void measure() throws IOException {
        String model = System.getProperty("benchmark.model", "gemma3:1b");
        int maxChars = Integer.getInteger("benchmark.maxChars", 12000);
        int numCtx = Integer.getInteger("benchmark.numCtx", 8192);

        AppProperties properties = new AppProperties("uploads", "http://localhost:5173",
                new AppProperties.Ai("ollama", model, maxChars, numCtx, BENCHMARK_TIMEOUT_SECONDS, 10, 0,
                        "http://localhost:11434"),
                new AppProperties.Auth(7));
        OllamaClient client = new OllamaClient(properties, AiConfig.buildOllamaRestClient(properties),
                JsonMapper.builder().build());
        TextLimiter limiter = new TextLimiter(properties);
        QuizValidator validator = new QuizValidator();
        PdfTextExtractor extractor = new PdfTextExtractor();

        Files.createDirectories(OUTPUTS);
        if (!Files.exists(TABLE)) {
            Files.writeString(TABLE, TABLE_HEADER, StandardCharsets.UTF_8);
        }

        // Incalzirea, nemasurata: modelul se incarca in memorie o singura data.
        client.answer("Text scurt.", List.of(), "Spune doar: gata.");

        List<Path> pdfs;
        try (Stream<Path> files = Files.list(PDFS)) {
            pdfs = files.filter(p -> p.toString().endsWith(".pdf")).sorted().toList();
        }
        // -Dbenchmark.only=abs,console: doar PDF-urile al caror nume contine una dintre bucati.
        String only = System.getProperty("benchmark.only", "");
        if (!only.isBlank()) {
            List<String> parts = List.of(only.split(","));
            pdfs = pdfs.stream().filter(p -> parts.stream().anyMatch(part -> p.getFileName().toString().contains(part.strip()))).toList();
        }
        for (Path pdf : pdfs) {
            measureOne(model, numCtx, pdf, client, limiter, validator, extractor);
        }
    }

    private void measureOne(String model, int numCtx, Path pdf, OllamaClient client, TextLimiter limiter,
                            QuizValidator validator, PdfTextExtractor extractor) throws IOException {
        String name = pdf.getFileName().toString().replace(".pdf", "");
        ExtractedPdf extracted = extractor.extract(pdf);
        LimitedText limited = limiter.limit(extracted.text());
        String text = limited.text();
        int maxPrompt = 0;
        System.out.printf("%n=== %s pe %s: %d din %d caractere%n", model, name, text.length(), limited.originalLength());

        long start = System.nanoTime();
        String summary = safely(() -> client.summarize(text));
        double summarySeconds = seconds(start);
        maxPrompt = Math.max(maxPrompt, prompt(client));
        System.out.printf("rezumat: %.0f s%n", summarySeconds);

        int valid = 0;
        double quizSeconds = 0;
        String firstValidQuiz = null;
        for (int i = 1; i <= QUIZZES; i++) {
            start = System.nanoTime();
            String verdict;
            try {
                List<GeneratedQuestion> questions = validator.validate(client.generateQuiz(text, QUESTIONS), QUESTIONS);
                valid++;
                verdict = "valid";
                if (firstValidQuiz == null) {
                    firstValidQuiz = formatQuiz(questions);
                }
            } catch (RuntimeException e) {
                verdict = "invalid: " + e.getMessage();
            }
            double s = seconds(start);
            quizSeconds += s;
            maxPrompt = Math.max(maxPrompt, prompt(client));
            System.out.printf("quiz %d: %.0f s, %s%n", i, s, verdict);
        }

        List<ChatTurn> history = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            history.add(new ChatTurn(ChatRole.USER, "Întrebarea " + i + " despre document."));
            history.add(new ChatTurn(ChatRole.AI, "Răspunsul " + i + ", din document."));
        }
        start = System.nanoTime();
        String chat = safely(() -> client.answer(text, history,
                "Care sînt cele mai importante două idei din document? Răspunde pe scurt."));
        double chatSeconds = seconds(start);
        maxPrompt = Math.max(maxPrompt, prompt(client));
        System.out.printf("chat: %.0f s%n", chatSeconds);

        String row = String.format("| %s | %s | %d / %d | %d | %d | %.0f | %.0f | %d | %.0f |%n",
                model, name, text.length(), limited.originalLength(), maxPrompt, numCtx,
                summarySeconds, quizSeconds / QUIZZES, valid, chatSeconds);
        Files.writeString(TABLE, row, StandardCharsets.UTF_8, StandardOpenOption.APPEND);

        String outputs = "# " + model + " pe " + name + "\n\n## Rezumat\n\n" + summary
                + "\n\n## Primul quiz valid\n\n" + (firstValidQuiz == null ? "(niciun quiz valid)" : firstValidQuiz)
                + "\n\n## Chat\n\nÎntrebarea: „Care sînt cele mai importante două idei din document?”\n\n" + chat + "\n";
        Files.writeString(OUTPUTS.resolve(model.replace(':', '-') + "-" + name + ".md"), outputs, StandardCharsets.UTF_8);
    }

    private static String formatQuiz(List<GeneratedQuestion> questions) {
        StringBuilder out = new StringBuilder();
        int n = 1;
        for (GeneratedQuestion q : questions) {
            out.append(n++).append(". ").append(q.text()).append("\n")
                    .append("   - A. ").append(q.optionA()).append("\n")
                    .append("   - B. ").append(q.optionB()).append("\n")
                    .append("   - C. ").append(q.optionC()).append("\n")
                    .append("   - D. ").append(q.optionD()).append("\n")
                    .append("   - Corect: ").append(q.correctOption()).append(". ").append(q.explanation()).append("\n\n");
        }
        return out.toString().strip();
    }

    private static String safely(java.util.function.Supplier<String> call) {
        try {
            return call.get();
        } catch (RuntimeException e) {
            return "(eroare: " + e.getMessage() + ")";
        }
    }

    private static int prompt(OllamaClient client) {
        return client.lastMetrics() == null ? 0 : client.lastMetrics().promptEvalCount();
    }

    private static double seconds(long start) {
        return (System.nanoTime() - start) / 1e9;
    }
}
