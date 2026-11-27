# ai-study-hub, faza 4: AI-ul real — plan de implementare

> **Pentru agenți:** SUB-SKILL OBLIGATORIU: superpowers:subagent-driven-development
> (recomandat) sau superpowers:executing-plans, ca planul să fie executat task cu
> task. Pașii folosesc căsuțe (`- [ ]`) pentru urmărire.

**Ținta:** în locul AI-ului fals răspunde un model Ollama local, ales prin măsurare
pe laptop. Rezumatul, chat-ul și quiz-ul merg cu el, iar demo-ul din spec §14 merge
de la cap la coadă.

**Arhitectura:** se adaugă `OllamaClient`, a doua implementare a interfeței
`AiClient`, aleasă cu `app.ai.provider=ollama` (D36). Restul serverului nu se
schimbă: priza rămâne aceeași, se schimbă doar aparatul.

- **`OllamaClient`** vorbește cu `POST /api/chat`, printr-un `RestClient` propriu.
- **Quiz-ul** cere un răspuns după o schemă JSON (`format`), iar `QuizValidator`
  din faza 1 îl verifică mai departe.
- **Măsurarea** trece prin același cod. E un test JUnit care pornește doar la cerere
  și scrie rezultatele în `docs\masurare-ai.md`.

**Stack:** Ollama v0.40.6, verificat pe 20 octombrie. Modelele `gemma3:1b`
(806 MB) și `gemma3:4b` (3,4 GB), cu `qwen3:4b` (2,5 GB) ca rezervă (D62).
`RestClient` din Spring 7, `MockRestServiceServer` în teste.

**Spec:** `docs\superpowers\specs\2026-10-03-ai-study-hub-design.md`, §6.5 și faza 4
din §10. Planul pornește după fazele 1–3.

## Constrângeri globale

- **Folderul:** `SCD-Proiect\server\` pentru cod. Comenzile sînt cele din faza 1.
- **API-ul Ollama** e `POST <app.ai.ollama-url>/api/chat`, cu
  `{ model, messages, stream: false, format?, options: { num_ctx, temperature }, keep_alive: "30m" }`.
  Documentația, verificată pe 20 octombrie, acceptă la `format` fie `"json"`, fie o
  schemă JSON.
- **`keep_alive: "30m"`** ține modelul încărcat între pașii demo-ului, ca prima
  cerere să nu plătească încărcarea de fiecare dată.
- **Setările noi** din `application.properties`:
  `app.ai.ollama-url=http://localhost:11434`. Restul (`model`, `max-chars`,
  `num-ctx`, `timeout-seconds`) există din faza 1 și primesc valorile alese în
  Task 3.
- **`AppProperties.Ai`** primește la final câmpul `String ollamaUrl`.
  `TestProperties.defaults()` folosește `"http://ollama.test"`. Se adaugă
  `TestProperties.withModel(String)`.
- **Nimic din afara pachetului `ai` și din afara setărilor nu se schimbă,** cu o
  singură excepție: `QuizWorker` nu se atinge, fiindcă reîncercarea și validarea
  există deja.
- **Prompturile** stau în `OllamaClient`, ca text blocks (spec §6.5). Tudor le
  ajustează în Task 4.
- **Metoda mixtă:** `OllamaClient` e parte unică, deci îl scrie Claude. Tudor
  ajustează prompturile (spec §10). Commit-urile, ca în fazele trecute.
- **Descărcări:** instalatorul Ollama, 1,6 GB; `gemma3:1b`, 806 MB; `gemma3:4b`,
  3,4 GB; `qwen3:4b`, 2,5 GB, doar dacă e nevoie de rezervă. Fiecare se face doar
  după ce Tudor spune da.
- **PDF-urile de curs pentru măsurare** stau în `docs\pdf-curs\`, adăugat în
  `.gitignore`, fiindcă sînt materialele profesorilor.

## Completări la spec, făcute la scrierea planului

Intră în spec ca D62–D68, în același commit cu planul:

- **D62.** Candidatul de ~4B e `gemma3:4b`, din aceeași familie cu `gemma3:1b`.
  `qwen3:4b` e rezerva, doar dacă `gemma3:4b` nu trece pragurile. Atunci cererea
  primește `think: false`, prin setarea `app.ai.think`.
- **D63.** Pragurile de alegere a modelului, pe laptop:
  - un quiz de 5 întrebări e valid din prima în cel puțin 4 încercări din 5;
  - quiz-ul vine în cel mult 90 de secunde, iar rezumatul în cel mult 60.
  - Dintre modelele care trec, câștigă cel cu rezumatele mai bune, după nota lui
    Tudor.
  - Dacă niciunul nu trece pragul de timp, măsurarea se reia cu `max-chars` 8000.
    Dacă tot nu trece, Tudor alege între timp și calitate.
- **D64.** Măsurarea trece prin codul real, `OllamaClient`, `TextLimiter` și
  `QuizValidator`, într-un test care rulează doar cu `-Dbenchmark=true`. Rezultatele
  intră în `docs\masurare-ai.md`.
- **D65.** `RestClient`-ul pentru Ollama e un bean propriu, în `AiConfig`, construit
  cu `RestClient.builder()`, fără un starter nou. Are 5 secunde pentru conectare și
  `timeout-seconds` pentru citire.
- **D66.** `num_ctx` se alege din măsurare: cel mai mic dintre 4096, 8192 și 16384
  care încape cel mai mare `prompt_eval_count` măsurat, plus 2048 pentru răspuns.
  Când `prompt_eval_count` ajunge la `num_ctx`, serverul scrie un avertisment în log,
  fiindcă Ollama taie textul fără să anunțe.
- **D67.** Prompturile cer răspunsul în limba documentului. E propunerea lui Claude,
  confirmată sau schimbată de Tudor în Task 3, după ce vede răspunsurile.
- **D68.** După faza 4, `app.ai.provider=ollama` e implicit în
  `application.properties`. AI-ul fals rămâne pentru lucrul fără Ollama, prin
  fișierul local, și pentru teste.

## Unde trebuie să fie atent review-ul

1. **Ollama e oprit sau modelul nu e descărcat.** Rezumatul și quiz-ul ajung
   `FAILED`, cu notificare, iar chat-ul arată „AI-ul n-a răspuns”. Serverul nu cade.
   Testul: `OllamaClientTest.unreachableOllamaBecomesAiException`, plus Task 5, pasul
   4.
2. **Modelul întoarce JSON stricat sau cu alt număr de întrebări.** Se reîncearcă o
   dată, apoi `FAILED`. Testele: `OllamaClientTest.invalidQuizJsonBecomesAiException`
   și `QuizWorkerTest` din faza 1.
3. **Prompt-ul trece de context.** Avertismentul apare în log, iar măsurarea arată
   `prompt_eval_count` lângă `num_ctx`. Task 3, pasul 4.
4. **Prima cerere după o pauză e mult mai lentă,** fiindcă modelul se încarcă din
   nou. `keep_alive: "30m"`, plus încălzirea dinaintea demo-ului din Task 5, pasul 3.
5. **Un PDF în engleză, cu întrebarea pusă în română.** Răspunsul respectă regula de
   limbă hotărâtă în Task 3. Task 5, pasul 2.

---

## Structura fișierelor

```
server\src\main\java\aistudyhub\server\ai\
├── OllamaClient.java            implementarea AiClient; prompturile
├── OllamaChatRequest.java       record-urile cererii, cu numele JSON ale Ollama
├── OllamaChatResponse.java      message, prompt_eval_count, eval_count, total_duration
├── OllamaMetrics.java           ultimele cifre, pentru log și pentru măsurare
├── QuizPayload.java             { "questions": [...] }, forma JSON a quiz-ului
└── AiConfig.java                bean-ul RestClient pentru Ollama
server\src\test\java\aistudyhub\server\ai\
├── OllamaClientTest.java
└── OllamaBenchmarkTest.java     doar cu -Dbenchmark=true
docs\
├── masurare-ai.md               tabelul măsurătorilor și decizia
├── masurare-ai\                 rezumatele și quiz-urile generate, de citit
├── pdf-curs\                    PDF-urile reale, în afara git-ului
└── explicatii\ai-ul-real.md
```

---

### Task 1: Ollama și modelele

**Cine face:** Tudor instalează. Claude verifică.

- [ ] **Step 1: Claude cere acordul pentru descărcări**

Instalatorul are 1,6 GB, `gemma3:1b` 806 MB, iar `gemma3:4b` 3,4 GB. Claude așteaptă
„da”.

- [ ] **Step 2: Tudor instalează Ollama**

1. Descarci `OllamaSetup.exe` de pe `https://ollama.com/download` și îl rulezi cu
   opțiunile implicite.
2. După instalare, Ollama pornește singur, cu o iconiță lângă ceas.

- [ ] **Step 3: Claude descarcă modelele și verifică**

Run: `ollama --version && ollama pull gemma3:1b && ollama pull gemma3:4b && ollama list`
Expected: versiunea, apoi `gemma3:1b` și `gemma3:4b` în listă.

Run: `curl -s http://localhost:11434/api/chat -d '{"model":"gemma3:1b","stream":false,"format":"json","messages":[{"role":"user","content":"Raspunde cu {\"ok\": true}"}]}'`
Expected: un JSON cu `"message":{"role":"assistant","content":"{\"ok\": true}..."}` și
`"done":true`.

- [ ] **Step 4: Ghidul**

În `docs\ghid-instalare.md` se adaugă secțiunea „Ollama”: instalarea, cele două
`ollama pull` și verificarea cu `ollama list`.

Commit: `Ghidul: Ollama si modelele`, cu `Co-Authored-By`, apoi `git push`.

---

### Task 2: `OllamaClient`

**Cine scrie:** Claude, ca exemplu explicat. E partea unică din spec §11.

**Files:**
- Create: `ai\OllamaClient.java`, `OllamaChatRequest.java`, `OllamaChatResponse.java`,
  `OllamaMetrics.java`, `QuizPayload.java`, `AiConfig.java`
- Modify: `config\AppProperties.java`, cu `ollamaUrl`; `application.properties`;
  `TestProperties.java`
- Create (test): `ai\OllamaClientTest.java`

**Interfaces:**
- Consumes: `AiClient`, `ChatTurn`, `ChatRole`, `GeneratedQuestion`, `AiException`
  (faza 1), `AppProperties`, `JsonMapper`.
- Produces:
  - **`OllamaClient implements AiClient`,** cu
    `@ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")` și
    metoda în plus `OllamaMetrics lastMetrics()`;
  - **`record OllamaMetrics(int promptEvalCount, int evalCount, long totalDurationMs)`;**
  - **`record OllamaChatRequest(String model, List<Message> messages, boolean stream, Object format, Map<String, Object> options, @JsonProperty("keep_alive") String keepAlive)`,**
    cu `record Message(String role, String content)` și `format` omis când e `null`;
  - **`record OllamaChatResponse(OllamaChatRequest.Message message, boolean done, @JsonProperty("prompt_eval_count") Integer promptEvalCount, @JsonProperty("eval_count") Integer evalCount, @JsonProperty("total_duration") Long totalDuration)`;**
  - **`record QuizPayload(List<GeneratedQuestion> questions)`;**
  - **`AiConfig`:** `@Bean @ConditionalOnProperty(... "ollama") RestClient ollamaRestClient(AppProperties)`,
    care cheamă `static RestClient buildOllamaRestClient(AppProperties)`. Metoda
    statică e refolosită de măsurare.
- Constructori: `OllamaClient(AppProperties, RestClient ollamaRestClient, JsonMapper)`.

**Forma mesajelor:**

| Cererea | Mesajele | Opțiuni |
|---|---|---|
| rezumat | `system`: instrucțiunile; `user`: „Document:\n” + text | `temperature` 0.3 |
| quiz | `system`: instrucțiunile, cu numărul de întrebări; `user`: „Document:\n” + text | `format` = schema, `temperature` 0.2 |
| chat | `system`: instrucțiunile + „Document:\n” + text; apoi istoricul, cu `USER` ca `user` și `AI` ca `assistant`; la final `user`: întrebarea | `temperature` 0.4 |

**Schema quiz-ului:** un obiect cu `questions`, un array cu `minItems` = `maxItems` =
numărul cerut. Fiecare element are `text`, `optionA`, `optionB`, `optionC`,
`optionD`, `correctOption` (enum A, B, C, D) și `explanation`, toate `string` și
`required`.

- [ ] **Step 1: Scrie testul care pică**

```java
class OllamaClientTest {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://ollama.test");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    OllamaClient client = new OllamaClient(TestProperties.withModel("gemma3:4b"), builder.build(), JsonMapper.builder().build());

    static String reply(String content) {   // răspunsul Ollama, cu prompt_eval_count 900
        return "{\"message\":{\"role\":\"assistant\",\"content\":" + quote(content) + "},\"done\":true,\"prompt_eval_count\":900,\"eval_count\":120,\"total_duration\":5000000000}";
    }

    @Test void summaryRequestHasModelNoStreamNumCtxAndKeepAlive() {
        server.expect(requestTo("http://ollama.test/api/chat")).andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.model").value("gemma3:4b"))
            .andExpect(jsonPath("$.stream").value(false))
            .andExpect(jsonPath("$.options.num_ctx").value(8192))
            .andExpect(jsonPath("$.keep_alive").value("30m"))
            .andExpect(jsonPath("$.messages[0].role").value("system"))
            .andExpect(jsonPath("$.messages[1].content").value(containsString("Textul cursului")))
            .andExpect(jsonPath("$.format").doesNotExist())
            .andRespond(withSuccess(reply("Rezumat"), MediaType.APPLICATION_JSON));
        assertThat(client.summarize("Textul cursului")).isEqualTo("Rezumat");
        assertThat(client.lastMetrics()).isEqualTo(new OllamaMetrics(900, 120, 5000));
    }
    @Test void quizRequestSendsSchemaWithExactCount()   // $.format.properties.questions.minItems == 5, maxItems == 5, $.format.properties.questions.items.properties.correctOption.enum == ["A","B","C","D"]
    @Test void quizJsonIsParsedIntoQuestions()          // content = {"questions":[2 întrebări]} → 2 GeneratedQuestion cu câmpurile din JSON
    @Test void invalidQuizJsonBecomesAiException()      // content "nu e json" → AiException
    @Test void chatHistoryMapsRolesInOrder()            // istoric [USER "a", AI "b"], întrebarea "c" → messages[1] user "a", [2] assistant "b", [3] user "c"; messages[0] system conține textul documentului
    @Test void serverErrorBecomesAiException()          // withServerError() → AiException, mesajul conține "Ollama a răspuns cu eroare"
    @Test void unreachableOllamaBecomesAiException()    // withException(new IOException("refused")) → AiException, mesajul conține "Ollama nu răspunde"
    @Test void modelNameIsTheConfiguredOne()            // "gemma3:4b"
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest=OllamaClientTest`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie fișierele din `ai\`**

- **`RestClientException`-urile** devin `AiException`:
  - `ResourceAccessException` înseamnă „Ollama nu răspunde”;
  - un răspuns 4xx sau 5xx înseamnă „Ollama a răspuns cu eroare <cod>”.
- **`QuizPayload`** se citește cu `JsonMapper`. O `JacksonException` devine
  `AiException("Quiz-ul primit nu e JSON valid")`.
- **După fiecare răspuns** se rețin `OllamaMetrics`. Când
  `promptEvalCount >= numCtx`, se scrie în log un `warn`: „Prompt-ul a umplut
  contextul (<n> tokeni din <numCtx>); Ollama a tăiat textul.” (D66).
- **Prompturile** sînt prima versiune a lui Claude:
  - rezumatul: puncte esențiale, 5–8 idei, fără informații din afara documentului;
  - quiz-ul: exact N întrebări grilă, o singură variantă corectă, explicația din
    document;
  - chat-ul: răspunde doar din document, iar dacă documentul nu conține răspunsul,
    spune asta.
  - Toate trei cer răspunsul în limba documentului (D67).

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`. Testele din faza 1 trec și ele, cu AI-ul fals.

- [ ] **Step 5: Verificarea pe viu**

În `application-local.properties`: `app.ai.provider=ollama` și
`app.ai.model=gemma3:1b`. Pornești serverul și, din Postman, generezi un rezumat pe
`text.pdf`.
Expected: `SUMMARY_READY`, cu un rezumat adevărat. `model_name` e `gemma3:1b`, iar
log-ul nu are avertismentul de context.

- [ ] **Step 6: Commit**

`Server: OllamaClient, a doua implementare a AiClient`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 3: Măsurarea modelelor și alegerea

**Cine face:** Claude scrie măsurarea și o rulează. Tudor dă PDF-urile, citește
rezultatele și hotărăște.

**Files:**
- Create (test): `ai\OllamaBenchmarkTest.java`
- Create: `docs\masurare-ai.md`, `docs\masurare-ai\`
- Modify: `.gitignore`, cu `docs/pdf-curs/`; `application.properties`, cu valorile
  alese; spec-ul, la §17 și §6.5

**Interfaces:**
- Consumes: `AiConfig.buildOllamaRestClient`, `OllamaClient.lastMetrics()`,
  `PdfTextExtractor`, `TextLimiter`, `QuizValidator`.

- [ ] **Step 1: Tudor pune 2–3 PDF-uri de curs**

În `SCD-Proiect\docs\pdf-curs\` pui două sau trei PDF-uri reale de curs, de 10–40 de
pagini, unul în română și, dacă ai, unul în engleză. Le iei din
`Documents\Facultate\`.

- [ ] **Step 2: Scrie `OllamaBenchmarkTest`**

Testul are `@EnabledIfSystemProperty(named = "benchmark", matches = "true")` și
citește:

- `-Dbenchmark.model`, implicit `gemma3:1b`;
- `-Dbenchmark.maxChars`, implicit `app.ai.max-chars`;
- `-Dbenchmark.numCtx`, implicit 8192.

Pentru fiecare PDF din `../docs/pdf-curs/`:

1. extrage textul și îl taie cu `TextLimiter`;
2. face o cerere de încălzire, nemăsurată;
3. face 1 rezumat, apoi 5 quiz-uri de câte 5 întrebări. Fiecare quiz trece prin
   `QuizValidator`, iar validitatea se numără din prima, fără reîncercare;
4. face 1 întrebare de chat, cu 10 mesaje inventate în istoric;
5. adaugă un rând în `../docs/masurare-ai.md`;
6. scrie primul rezumat, primul quiz valid și răspunsul din chat în
   `../docs/masurare-ai/<model>-<pdf>.md`.

Rândul din tabel are coloanele: model, PDF, caractere trimise din total, cel mai
mare `prompt_eval_count`, `num_ctx`, timpul rezumatului, timpul mediu al unui quiz,
quiz-uri valide din 5 și timpul chat-ului.

- [ ] **Step 3: Rulează pentru cele două modele**

Run: `./mvnw -q test -Dtest=OllamaBenchmarkTest -Dbenchmark=true -Dbenchmark.model=gemma3:1b`
Apoi la fel, cu `-Dbenchmark.model=gemma3:4b`.
Expected: câte un rând pe PDF și model în `docs/masurare-ai.md`. Fiecare rulare poate
dura 10–30 de minute, deci rulează în fundal.

- [ ] **Step 4: Aplică regulile**

- **Contextul (D66):** `num_ctx` = cel mai mic dintre 4096, 8192 și 16384 cu
  `max(prompt_eval_count) + 2048 ≤ num_ctx`. Dacă `prompt_eval_count` a atins 8192 la
  vreun rând, se reia rândul cu `-Dbenchmark.numCtx=16384`.
- **Pragurile (D63):** se marchează în tabel care model trece.
- **Dacă niciun model nu trece pragul de timp,** se reiau ambele cu
  `-Dbenchmark.maxChars=8000`.
- **Dacă `gemma3:4b` nu dă 4 din 5 quiz-uri valide,** se măsoară și `qwen3:4b`, cu
  `app.ai.think=false` (D62), după ce Tudor e de acord cu descărcarea. Pentru asta,
  `AppProperties.Ai` primește la final câmpul `Boolean think`, iar
  `OllamaChatRequest` primește câmpul `Boolean think`, omis când e `null`. Un test
  nou în `OllamaClientTest`, `thinkIsSentOnlyWhenConfigured`, verifică trimiterea
  lui. Dacă se rămâne la Gemma, câmpul nu se adaugă.

- [ ] **Step 5: Tudor citește și hotărăște**

Tudor citește rezumatele și quiz-urile din `docs\masurare-ai\` și dă fiecărui model o
notă de la 1 la 5 pentru rezumate. Apoi hotărăște, pe baza tabelului:

1. modelul;
2. limba răspunsurilor: în limba documentului, cum propune D67, sau mereu în română;
3. dacă `max-chars` rămâne 12.000.

Claude scrie decizia sub tabel, cu cifrele care au dus la ea.

- [ ] **Step 6: Valorile în configurație și în spec**

- **`application.properties`:** `app.ai.provider=ollama`, `app.ai.model`,
  `app.ai.max-chars` și `app.ai.num-ctx`, cu valorile alese (D68).
- **În spec:**
  - la §17, rândul „Modelul de ~4B candidat…” trece la „Rezolvate”, cu trimitere la
    `docs\masurare-ai.md`;
  - la §6.5, „Provizoriu” se înlocuiește cu valorile alese.

- [ ] **Step 7: Commit**

`Masurarea modelelor si alegerea: <model>`, cu `Co-Authored-By`, apoi `git push`.
Commit separat în AIS-OS pentru spec.

---

### Task 4: Prompturile

**Cine scrie:** Tudor, cum cere spec §10. Claude revizuiește.

**Files:**
- Modify: `ai\OllamaClient.java`, doar textele prompturilor și `temperature`

- [ ] **Step 1: Tudor alege ce vrea să îmbunătățească**

Pornește de la ce a văzut în `docs\masurare-ai\`, de exemplu:

- rezumate prea lungi;
- întrebări prea ușoare;
- explicații care nu citează documentul;
- răspunsuri în altă limbă decât cea hotărâtă.

Le scrie ca listă la începutul lui `docs\masurare-ai.md`, sub „Ce schimb la
prompturi”.

- [ ] **Step 2: Tudor schimbă prompturile**

Câte o schimbare pe rând. După fiecare:

Run: `./mvnw -q test -Dtest=OllamaClientTest`
Expected: `BUILD SUCCESS`. Testele verifică forma cererii, nu textul exact.

- [ ] **Step 3: Măsurarea din nou, doar pentru modelul ales**

Run: `./mvnw -q test -Dtest=OllamaBenchmarkTest -Dbenchmark=true -Dbenchmark.model=<modelul ales>`
Expected: quiz-urile valide nu scad sub 4 din 5. Tudor compară rezumatele noi cu cele
vechi și notează ce s-a schimbat.

- [ ] **Step 4: Review, explicare, commit**

Claude revizuiește fără să rescrie. Tudor explică:

- ce face fiecare parte a prompt-ului;
- de ce quiz-ul are `format`;
- ce ar însemna RAG și de ce nu-l folosim.

Commit-ul lui Tudor, apoi `git push`.

---

### Task 5: Verificarea fazei 4

**Cine face:** amândoi.

**Files:**
- Create: `docs\explicatii\ai-ul-real.md`
- Modify: `docs\jurnal.md`, `docs\verificare-web.md` (W12.x), `docs\verificare-android.md` (A8.x)
- Create: `docs\design\2026-10-20-ai-study-hub-faza-4.md`, o copie a planului
- Modify, în AIS-OS: `Facultate\ai-study-hub\CLAUDE.md`, `Facultate\memory\stare.md`

- [ ] **Step 1: Toate testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`, fără `OllamaBenchmarkTest`, care e sărit.

- [ ] **Step 2: Cu modelul ales, pe web**

Tudor face pe un PDF de curs real:

- W12.1 — un rezumat → apare în timpul din `docs\masurare-ai.md`, în limba hotărâtă.
- W12.2 — un quiz de 5 → gata, cu întrebări din document.
- W12.3 — în chat, o întrebare despre document → un răspuns din document.
- W12.4 — o întrebare din afara documentului → modelul spune că documentul nu conține
  răspunsul.
- W12.5 — dacă există un PDF în engleză, întrebarea pusă în română → răspunsul
  respectă regula de limbă.
- W12.6 — un PDF mai lung decât limita → „AI-ul a văzut primele X din Y caractere.”.

- [ ] **Step 3: Demo-ul întreg cu AI-ul real**

1. **Încălzirea:** cu 2 minute înainte, Claude cere un rezumat scurt pe `text.pdf`,
   ca modelul să fie încărcat.
2. **Demo-ul:** pașii 1–5 din spec §14, cu telefonul prin hotspot.
3. **A8.1** — totul merge; timpii se notează în jurnal.

- [ ] **Step 4: Ollama oprit**

Tudor închide Ollama din iconița de lângă ceas.

- W12.7 — un rezumat → „Eșuat”, cu notificare.
- W12.8 — un quiz → „Eșuat”, după reîncercare.
- W12.9 — în chat → „AI-ul n-a răspuns, scrie din nou.”.

Serverul nu cade. Apoi Tudor repornește Ollama, iar „Încearcă din nou” merge.

- [ ] **Step 5: Priza, ca argument de prezentare**

Cu `app.ai.provider=fake` în fișierul local și serverul repornit, aplicația merge
din nou cu „[AI fals]”, fără nicio altă schimbare. Se pune înapoi `ollama`.

- [ ] **Step 6: Explicația**

`docs/explicatii/ai-ul-real.md`. Pe înțeles: meditatorul are o masă de lucru de o
anumită mărime, adică contextul. Ce nu încape pe masă cade pe jos fără să-ți spună,
de aceea măsurăm și tăiem noi, la vedere. Tehnic:

- `/api/chat`, rolurile `system`, `user` și `assistant`;
- `num_ctx` și `prompt_eval_count`;
- `format` cu schemă, plus validarea;
- `temperature`;
- de ce fără RAG (D7): ce ar adăuga embeddings și o bază vectorială, și de ce nu
  merită aici;
- cifrele din `docs\masurare-ai.md`.

Apoi Claude i-o explică lui Tudor, iar Tudor o explică înapoi.

- [ ] **Step 7: Jurnalul și commit-ul**

`docs/jurnal.md`, secțiunea `## Faza 4 · AI-ul real · <data>`. Commit:
`Faza 4: AI-ul real, masurat si verificat`, cu `Co-Authored-By`, apoi `git push`.

- [ ] **Step 8: AIS-OS**

- **`Facultate\ai-study-hub\CLAUDE.md`:** stadiul, plus modelul ales la C.
- **`Facultate\memory\stare.md`:** pasul următor e faza 5.

Commit în AIS-OS, doar pe aceste fișiere.

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
