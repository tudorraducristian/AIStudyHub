# ai-study-hub, faza 1: serverul — plan de implementare

> **Pentru agenți:** SUB-SKILL OBLIGATORIU: superpowers:subagent-driven-development
> (recomandat) sau superpowers:executing-plans, ca planul să fie executat task cu
> task. Pașii folosesc căsuțe (`- [ ]`) pentru urmărire.

**Ținta:** tot API-ul din spec §5, adică 28 de endpoint-uri, merge cu „AI-ul fals”.
Lucrul greu rulează în fundal, iar rezultatul ajunge pe WebSocket. Testele de logică
trec, iar colecția Postman acoperă tot.

**Arhitectura:** monolit Spring Boot. Câte un pachet pe entitate principală (D32).
Fiecare cerere trece prin `AuthInterceptor` → `Controller` → `Service` →
`Repository`. Patru operații pornesc lucru în fundal (`@Async`, 2 fire); rezultatul
lor trece prin `NotificationService`, care îl salvează și îl trimite pe WebSocket.
AI-ul stă în spatele interfeței `AiClient`, iar în faza asta răspunde `FakeAiClient`.

**Stack:** Spring Boot 4.1.1, Java 21, Maven prin `mvnw`, MySQL 8.4, Hibernate prin
`spring-boot-starter-data-jpa`, Jackson 3 (`tools.jackson.databind.json.JsonMapper`),
`spring-security-crypto` 7.1.1 doar pentru BCrypt, Apache PDFBox 3.0.8, H2 2.4.240
în teste, JUnit Jupiter, Mockito, AssertJ.

**Spec:** `docs\superpowers\specs\2026-10-03-ai-study-hub-design.md`. Planul acoperă
faza 1 din spec §10. Pornește după planul fazei 0, adică din repo-ul `ai-study-hub`
cu parola deja scoasă din cod.

## Constrângeri globale

- **Folderul:** `C:\Users\40747\OneDrive\Documents\Facultate\An 4\Semestrul 1\SCD-Proiect\`.
  Comenzile Maven pornesc din `server\` și sînt pentru Git Bash: `./mvnw -q test`,
  `./mvnw -q test -Dtest=NumeTest`, `./mvnw -q spring-boot:run`.
- **Pachetul rădăcină** e `aistudyhub.server`. Numele din cod sînt în engleză.
  Mesajele pentru utilizator sînt în română, cu diacritice, exact cum le dă planul.
- **Stilul (D12, D42):**
  - injecție prin constructor scris de mână, cu câmpuri `final`. Parametrii vin
    exact în ordinea de la „Constructori” din blocul Interfaces al task-ului, fiindcă
    testele scrise înaintea codului depind de ea;
  - fără `@Autowired` pe câmp și fără `@RequiredArgsConstructor`;
  - entitățile au `@Getter`, `@Setter` și `@NoArgsConstructor` de la Lombok, fără
    `@Data`.
- **Entitățile (D39):**
  - `@Table(name = "...")` cu numele din spec §4.1;
  - `id` e `Long`, cu `@GeneratedValue(strategy = GenerationType.IDENTITY)`;
  - stările și tipurile sînt `@Enumerated(EnumType.STRING)`;
  - relațiile sînt doar `@ManyToOne(optional = false)`, de la copil la părinte, cu
    `@OnDelete(action = OnDeleteAction.CASCADE)`. Fetch-ul rămâne cel implicit.
    Nu există `@OneToMany`;
  - textele lungi sînt `@Lob` (D41): `extractedText`, `Summary.content` și
    `ChatMessage.content`.
- **Orele** sînt `LocalDateTime.now(clock)`, cu `Clock` injectat. Nu se cheamă
  niciodată `LocalDateTime.now()` fără ceas.
- **DTO-urile** sînt `record`-uri, cu `static X from(Entitate e)` unde e nevoie.
  Entitățile nu ies niciodată din service.
- **Erorile (D43):** se aruncă doar `ApiException`, prin
  `ApiException.badRequest / unauthorized / notFound / conflict(String mesaj)`.
  Resursa altui utilizator e mereu 404 (D26).
- **Utilizatorul curent (D44):** controller-ele primesc
  `@RequestAttribute(AuthInterceptor.USER_ID) Long userId`.
- **Lucrul în fundal (D40):** endpoint-ul cheamă întâi service-ul, care salvează
  rândul `PROCESSING` și se termină, cu tranzacția închisă. Abia apoi cheamă metoda
  `@Async` a worker-ului, cu `id`-ul. Fiecare worker:
  - prinde orice excepție și trece rândul pe `FAILED`, ca să nu rămână niciodată
    `PROCESSING`;
  - iese fără eroare dacă rândul nu mai există.
- **Metoda mixtă (spec §11).** Fiecare task spune cine scrie:
  - **Claude (exemplu explicat):** scrie codul și o explicație în `docs\explicatii\`,
    întâi analogia, apoi tehnic. Apoi i-o explică lui Tudor.
  - **Tudor (repetiție):** Claude scrie și comite testele întâi. Tudor scrie codul
    până trec, iar Claude revizuiește fără să rescrie. La final, Tudor răspunde la
    cele patru întrebări din spec §11 pentru endpoint-urile lui.
- **Commit-urile lui Claude** se termină cu
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Ale lui Tudor sînt doar
  ale lui. Mesajele sînt în română, fără diacritice. După commit-urile unui task
  urmează `git push`.
- **Postman (D47):** colecția e `docs\postman\ai-study-hub.postman_collection.json`,
  în format v2.1. Fiecare task își adaugă cererile. Numele unei cereri începe cu
  marcajul ei: `[cont]`, `[CRUD n]`, `[complex n]` sau `[complex n, custom]`, cu `n`
  din spec §5.2 și §5.4. Cine face task-ul adaugă cererile. Tudor le face în Postman
  și exportă colecția peste fișier (**Export → Collection v2.1**).
- **Verificarea pe viu** o face Claude, cu serverul pornit în fundal și oprit după,
  prin PID-ul de pe 8083 (`taskkill //PID <pid> //F //T`). Datele rămân în
  `bazadate` de la un task la altul.
- **Descărcări:** Maven aduce la Task 1 cam 6 MB: PDFBox cu FontBox și
  `pdfbox-io`, `commons-logging`, `spring-security-crypto`, Hibernate Validator și
  H2. Se face doar după ce Tudor spune da.
- **Riscul R1:** dacă build-ul dă `EPERM` sau `EBUSY`, sincronizarea OneDrive se pune
  pe pauză.

## Completări la spec, făcute la scrierea planului

Intră în spec ca D39–D47, în același commit cu planul:

- **D39.** Relațiile sînt doar `@ManyToOne`, de la copil la părinte, cu
  `@OnDelete(CASCADE)`. Ștergerea în cascadă o face MySQL, deci ordinea dintre
  `attempt_answers` și `questions` nu mai depinde de cod (spec §4.3). Respins:
  cascada din JPA pe `@OneToMany`, care cere colecții încărcate și ordine atentă.
- **D40.** Lucrul din fundal îl pornește controller-ul, după ce service-ul a salvat
  rândul (spec §6.3). La notare, încercarea se salvează cu `TransactionTemplate`, iar
  notificarea pleacă după commit. Respins: `@TransactionalEventListener`, un
  mecanism în plus de explicat.
- **D41.** Textul extras, rezumatul și mesajele de chat sînt `@Lob`, adică
  `longtext` în MySQL. Spec §4.1 spunea TEXT la rezumat și mesaje. Motiv: același
  tip pe MySQL și pe H2, fără limita de 64 KB.
- **D42.** Constructorii pentru injecție se scriu de mână, ca dependențele să se
  vadă (D12). Lombok rămâne doar pe entități.
- **D43.** O singură excepție pentru erori, `ApiException`, cu statusul și mesajul.
- **D44.** Utilizatorul curent ajunge în controller ca `@RequestAttribute`, pus de
  `AuthInterceptor`.
- **D45.** AI-ul fals simulează un eșec când textul conține `EROARE-AI`, ca stările
  `FAILED` să se poată verifica fără Ollama. Întârzierea lui e
  `app.ai.fake-delay-ms=1500`.
- **D46.** Worker-ul de chat primește id-ul mesajului întrebat. Istoricul sînt cele
  10 mesaje dinaintea lui, așa că două întrebări trimise repede primesc fiecare
  răspunsul ei.
- **D47.** Colecția Postman stă în `docs\postman\`. Cererile WebSocket nu intră în
  exportul v2.1, deci se fac de mână.

## Unde trebuie să fie atent review-ul

Cinci situații care pot apărea repede, cu comportamentul așteptat:

1. **Un worker dă o excepție neprevăzută.** Rândul ajunge `FAILED`, cu notificare,
   și nu rămâne `PROCESSING`. Testele: `DocumentProcessorTest.unexpectedErrorStillEndsInFailed`
   (Task 6) și `QuizWorkerTest.aiExceptionCountsAsAFailedTry` (Task 12).
2. **O parolă cu diacritice trece de 72 de octeți.** Contul nou primește 400, iar
   login-ul 401, niciodată 500. Testele: `AuthServiceTest.registerRejectsPasswordOver72Bytes`
   și `loginWithOver72BytePasswordGives401` (Task 2).
3. **Cineva cere după id resursa altui utilizator.** Primește 404 peste tot. Testul:
   `DocumentServiceUploadTest.courseOfAnotherUserGives404` (Task 6), plus verificarea
   cu două conturi din Task 17, pasul 4.
4. **Un tab de browser se închide sau telefonul pierde rețeaua.** Serverul scoate
   conexiunea moartă și trimite mai departe celorlalte. Testul:
   `SocketRegistryTest.failingSessionIsDroppedAndOthersStillReceive` (Task 4).
5. **Se urcă un fișier de peste 20 MB.** Răspunsul e 413, cu JSON, nu o conexiune
   tăiată. Testul: `GlobalExceptionHandlerTest.tooLargeUploadGives413` (Task 1), plus
   verificarea pe viu din Task 6, pasul 9.

---

## Structura fișierelor

```
SCD-Proiect\
├── docs\
│   ├── postman\ai-study-hub.postman_collection.json
│   ├── pdf-test\text.pdf, scanat.pdf, eroare-ai.pdf     făcute de Tudor (Task 6)
│   ├── explicatii\                                       câte una pe tipar (Claude)
│   └── jurnal.md                                         secțiunea fazei 1 (Task 17)
└── server\
    ├── pom.xml                                           dependențele noi (Task 1)
    └── src\
        ├── main\resources\application.properties         setările app.* (Task 1)
        ├── main\java\aistudyhub\server\
        │   ├── ServerApplication.java                    + @ConfigurationPropertiesScan
        │   ├── common\      ApiException, ErrorResponse, GlobalExceptionHandler, ProcessingStatus
        │   ├── config\      AppProperties, AppConfig, WebConfig, AsyncConfig,
        │   │                WebSocketConfig, StartupRecovery
        │   ├── user\        User, UserRepository
        │   ├── auth\        AuthToken, AuthTokenRepository, TokenService, IssuedToken,
        │   │                AuthService, AuthController, AuthInterceptor,
        │   │                RegisterRequest, LoginRequest, LoginResponse, UserDto
        │   ├── course\      Course, CourseRepository, CourseService, CourseController,
        │   │                CourseDto, CourseRequest
        │   ├── notification\ Notification, NotificationType, NotificationRepository,
        │   │                NotificationService, NotificationController, NotificationDto
        │   ├── websocket\   SocketEvent, SocketRegistry, NotificationSocketHandler,
        │   │                TokenHandshakeInterceptor
        │   ├── document\    Document, DocumentRepository, DocumentService,
        │   │                DocumentController, DocumentProcessor, PdfStorage,
        │   │                PdfTextExtractor, ExtractedPdf, PdfExtractionException,
        │   │                DocumentDto, DocumentDetailDto
        │   ├── ai\          AiClient, ChatRole, ChatTurn, GeneratedQuestion, AiException,
        │   │                TextLimiter, LimitedText, FakeAiClient
        │   ├── summary\     Summary, SummaryRepository, SummaryService, SummaryWorker,
        │   │                SummaryController, SummaryDto
        │   ├── conversation\ Conversation, ChatMessage, ConversationRepository,
        │   │                ChatMessageRepository, ConversationService, ChatWorker,
        │   │                ConversationController, ConversationDto,
        │   │                ConversationDetailDto, ChatMessageDto,
        │   │                CreateConversationRequest, AskRequest
        │   ├── quiz\        Quiz, Question, QuizRepository, QuestionRepository,
        │   │                QuizValidator, InvalidQuizException, QuizService, QuizWorker,
        │   │                QuizController, QuizDto, QuizDetailDto, QuestionDto,
        │   │                CreateQuizRequest
        │   ├── attempt\     QuizAttempt, AttemptAnswer, QuizAttemptRepository,
        │   │                AttemptAnswerRepository, Grader, GradedAttempt, GradedAnswer,
        │   │                AttemptService, AttemptController, SubmitAttemptRequest,
        │   │                AnswerRequest, AttemptResultDto, AnswerResultDto, AttemptDto
        │   └── progress\    ProgressRepository, ProgressService, ProgressController,
        │                    CourseProgressDto, WeakQuestionDto
        └── test\java\aistudyhub\server\
            ├── TestProperties.java, Fixtures.java, PdfFixtures.java, TestData.java
            └── câte un *Test.java în pachetul clasei testate
```

`pkg\` se șterge în Task 3 (D33).

---

### Task 1: Pregătirea serverului

**Cine scrie:** Claude. E infrastructură, fără tipar de repetat.

**Files:**
- Modify: `server\pom.xml`, `server\src\main\resources\application.properties`,
  `ServerApplication.java`
- Create: `common\ApiException.java`, `common\ErrorResponse.java`,
  `common\GlobalExceptionHandler.java`, `common\ProcessingStatus.java`,
  `config\AppProperties.java`, `config\AppConfig.java`, `config\WebConfig.java`
- Create (test): `TestProperties.java`, `common\GlobalExceptionHandlerTest.java`

**Interfaces:**
- Produces:
  - `enum ProcessingStatus { PROCESSING, READY, FAILED }`;
  - `class ApiException extends RuntimeException`, cu `HttpStatus getStatus()` și
    fabricile `badRequest`, `unauthorized`, `notFound`, `conflict(String message)`;
  - `record ErrorResponse(int status, String message)`;
  - `record AppProperties(String uploadsDir, String corsOrigin, Ai ai, Auth auth)`,
    cu `record Ai(String provider, String model, int maxChars, int numCtx, int timeoutSeconds, int chatHistory, int fakeDelayMs)`
    și `record Auth(int tokenDays)`, legate de prefixul `app`;
  - în `AppConfig`, bean-urile `Clock clock()` (`Clock.systemDefaultZone()`) și
    `PasswordEncoder passwordEncoder()` (`new BCryptPasswordEncoder()`);
  - `WebConfig implements WebMvcConfigurer`, cu CORS pe `/api/**` pentru
    `appProperties.corsOrigin()`, pe metodele GET, POST, PUT, DELETE și OPTIONS;
  - în teste, `TestProperties.defaults()` (uploads `"uploads"`, cors
    `"http://localhost:5173"`, AI `fake`, `gemma3:1b`, 12000, 8192, 180, 10,
    întârziere 0, token 7 zile) și `TestProperties.withMaxChars(int)`.

- [ ] **Step 1: Cere acordul pentru descărcări**

Claude îi spune lui Tudor ce aduce Maven (cam 6 MB, lista din constrângeri) și
așteaptă „da”.

- [ ] **Step 2: Adaugă dependențele în `pom.xml`**

`spring-boot-starter-validation`, `spring-boot-starter-websocket`,
`org.springframework.security:spring-security-crypto` (fără versiune, vine din
Boot), `org.apache.pdfbox:pdfbox:3.0.8` și `com.h2database:h2` cu `scope test`.

- [ ] **Step 3: Completează `application.properties`**

Se adaugă, după liniile din faza 0:

```properties
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=21MB
server.tomcat.max-swallow-size=-1

app.uploads-dir=uploads
app.cors-origin=http://localhost:5173
app.ai.provider=fake
app.ai.model=gemma3:1b
app.ai.max-chars=12000
app.ai.num-ctx=8192
app.ai.timeout-seconds=180
app.ai.chat-history=10
app.ai.fake-delay-ms=1500
app.auth.token-days=7
```

`ServerApplication` primește `@ConfigurationPropertiesScan`.

- [ ] **Step 4: Scrie testul care pică**

```java
class GlobalExceptionHandlerTest {
    GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test void apiExceptionKeepsStatusAndMessage() {
        ResponseEntity<ErrorResponse> r = handler.handleApi(ApiException.notFound("Cursul nu există"));
        assertThat(r.getStatusCode().value()).isEqualTo(404);
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(404, "Cursul nu există"));
    }
    @Test void tooLargeUploadGives413() {
        ResponseEntity<ErrorResponse> r = handler.handleTooLarge(new MaxUploadSizeExceededException(20L * 1024 * 1024));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(413, "Fișierul depășește 20 MB"));
    }
    @Test void unexpectedErrorHidesDetails() {
        ResponseEntity<ErrorResponse> r = handler.handleUnexpected(new IllegalStateException("secret"));
        assertThat(r.getBody()).isEqualTo(new ErrorResponse(500, "Eroare neașteptată"));
    }
}
```

- [ ] **Step 5: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest=GlobalExceptionHandlerTest`
Expected: `COMPILATION ERROR`, cu `cannot find symbol` pentru `GlobalExceptionHandler`.

- [ ] **Step 6: Scrie `common\` și `config\`**

`GlobalExceptionHandler` e `@RestControllerAdvice` și are câte o metodă pentru
fiecare caz:

| Excepția | Răspunsul |
|---|---|
| `ApiException` | statusul și mesajul ei |
| `MethodArgumentNotValidException` | 400; mesajul e `câmp: mesaj` pentru fiecare eroare, unite cu `"; "` |
| `HttpMessageNotReadableException` | 400, `Corpul cererii nu e JSON valid` |
| `MethodArgumentTypeMismatchException` | 400, `Parametrul <nume> are o valoare greșită` |
| `MissingServletRequestParameterException`, `MissingServletRequestPartException` | 400, `Lipsește <nume>` |
| `MaxUploadSizeExceededException` | 413, `Fișierul depășește 20 MB` |
| orice altă `Exception` | 500, `Eroare neașteptată`; excepția se scrie în log |

- [ ] **Step 7: Rulează testul și vezi că trece**

Run: `./mvnw -q test -Dtest=GlobalExceptionHandlerTest`
Expected: `BUILD SUCCESS`.

- [ ] **Step 8: Pornește serverul**

Run: `./mvnw -q spring-boot:run`, în fundal.
Expected: `Started ServerApplication`, fără erori de legare a setărilor `app.*`.

- [ ] **Step 9: Commit**

```bash
git add server/pom.xml server/src
git commit -m "Server: dependentele fazei 1, setarile app si erorile ca JSON

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 2: Conturile și autentificarea (tiparul 3)

**Cine scrie:** Claude, ca exemplu explicat.

**Files:**
- Create: `user\User.java`, `user\UserRepository.java`, toate fișierele din `auth\`
- Modify: `config\WebConfig.java`, adică înregistrarea interceptorului
- Create (test): `Fixtures.java`, `auth\TokenServiceTest.java`, `auth\AuthServiceTest.java`
- Create: `docs\postman\ai-study-hub.postman_collection.json`,
  `docs\explicatii\autentificarea.md`

**Interfaces:**
- Consumes: `AppProperties`, `Clock`, `PasswordEncoder`, `ApiException` (Task 1).
- Produces:
  - `User`: `id`, `email`, `passwordHash`, `displayName`, `createdAt`;
  - `UserRepository`: `Optional<User> findByEmail(String)`, `boolean existsByEmail(String)`;
  - `AuthToken`: `id`, `token`, `user`, `createdAt`, `expiresAt`;
  - `AuthTokenRepository`: `Optional<AuthToken> findByToken(String)` și
    `@Transactional void deleteByToken(String)`;
  - `TokenService`: `IssuedToken issue(User user)`, `Optional<Long> findUserId(String token)`,
    `void revoke(String token)`, cu `record IssuedToken(String token, LocalDateTime expiresAt)`;
  - `AuthService`: `UserDto register(RegisterRequest)`, `LoginResponse login(LoginRequest)`,
    `void logout(String token)`;
  - `record RegisterRequest(@NotBlank @Email String email, @NotBlank @Size(min = 8, max = 72) String password, @NotBlank @Size(max = 50) String displayName)`;
  - `record LoginRequest(@NotBlank String email, @NotBlank String password)`;
  - `record LoginResponse(String token, String displayName, LocalDateTime expiresAt)`;
  - `record UserDto(Long id, String email, String displayName)`;
  - `AuthInterceptor`, cu constantele `USER_ID = "userId"` și `TOKEN = "token"`;
  - în teste, `Fixtures.user(Long id)`, cu emailul `"u<id>@test.ro"` și numele `"User <id>"`.
- Constructori: `TokenService(AuthTokenRepository, AppProperties, Clock)`;
  `AuthService(UserRepository, TokenService, PasswordEncoder, Clock)`;
  `AuthInterceptor(TokenService)`.

- [ ] **Step 1: Scrie testele care pică**

```java
class TokenServiceTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    AuthTokenRepository repo = mock(AuthTokenRepository.class);
    TokenService service = new TokenService(repo, TestProperties.defaults(), clock);

    @Test void issuedTokenHas43UrlSafeCharsAndExpiresIn7Days() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        IssuedToken t = service.issue(Fixtures.user(5L));
        assertThat(t.token()).matches("[A-Za-z0-9_-]{43}");
        assertThat(t.expiresAt()).isEqualTo(LocalDateTime.of(2026, 11, 9, 10, 0));
    }
    @Test void twoTokensAreDifferent()                   // două issue() → token-uri diferite
    @Test void validTokenGivesUserId()                   // expiră 2026-11-09 → Optional.of(5L)
    @Test void expiredTokenIsRejectedAndDeleted()        // expiră 2026-11-02T09:59 → empty, verify(repo).delete(token)
    @Test void unknownOrBlankTokenIsRejected()           // null, "", "nope" → empty
    @Test void revokeDeletesTheToken()                   // verify(repo).deleteByToken("abc")
}

class AuthServiceTest {
    // UserRepository și TokenService mock-uite, BCryptPasswordEncoder(4) adevărat, ceasul fix de mai sus
    @Test void registerNormalizesEmailAndHashesPassword()   // " Ana@Exemplu.RO " → salvat "ana@exemplu.ro"; encoder.matches("parola123", hash)
    @Test void registerRejectsUsedEmail()                   // existsByEmail → ApiException 409 "Emailul e deja folosit"
    @Test void registerRejectsPasswordOver72Bytes()         // "ă".repeat(37): 37 de caractere, 74 de octeți → 400, mesajul conține "72"
    @Test void loginReturnsTokenAndName()                   // LoginResponse(token, "Ana", expiresAt) din IssuedToken
    @Test void wrongPasswordAndUnknownEmailGiveSame401()    // ambele: 401 "Email sau parolă greșită"
    @Test void loginWithOver72BytePasswordGives401()        // 401, fără excepție de la BCrypt
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="TokenServiceTest,AuthServiceTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie `user\` și `auth\`**

- **Token-ul:** 32 de octeți din `SecureRandom`, cu
  `Base64.getUrlEncoder().withoutPadding()`.
- **Emailul** se normalizează cu `strip().toLowerCase(Locale.ROOT)` și la cont nou,
  și la login.
- **Limita de 72** se verifică în `AuthService` pe `getBytes(UTF_8).length`, înainte
  de BCrypt.
- **`AuthInterceptor`:**
  - lasă să treacă `OPTIONS`;
  - citește `Authorization: Bearer <token>`;
  - fără token valid, aruncă `ApiException.unauthorized("Trebuie să fii autentificat")`;
  - altfel pune `USER_ID` și `TOKEN` în cerere.
- **Înregistrarea:** pe `/api/**`, fără `/api/auth/register` și `/api/auth/login`.
- **`AuthController`:**
  - `POST /api/auth/register` → 201;
  - `POST /api/auth/login` → 200;
  - `POST /api/auth/logout` → 204, cu token-ul din `@RequestAttribute(AuthInterceptor.TOKEN)`.

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Verificarea pe viu**

Cu serverul pornit și `curl`, în ordine:

1. cont nou `ana@test.ro` → 201;
2. același cont din nou → 409;
3. login → 200, cu un token de 43 de caractere;
4. `GET /api/notifications` fără token → 401, cu `{"status":401,"message":"Trebuie să fii autentificat"}`;
5. logout → 204;
6. același token după logout → 401.

- [ ] **Step 6: Colecția Postman**

Colecția „AI Study Hub” are:

- **variabilele** `baseUrl` = `http://localhost:8083/api` și `token`;
- **autentificarea pe colecție** `Bearer {{token}}`;
- **folderele** „Cont”, „CRUD” și „Complexe”;
- **cererile** `[cont] Cont nou` și `[cont] Login`, fără autentificare, plus
  `[cont] Logout`. Scriptul de test al login-ului face
  `pm.collectionVariables.set("token", pm.response.json().token)`.

- [ ] **Step 7: Explicația**

`docs/explicatii/autentificarea.md`. Pe înțeles: brățara de la festival (spec §6.2).
Tehnic:

- drumul parolei: BCrypt la cont nou, `matches` la login;
- drumul token-ului: `issue`, header-ul, `AuthInterceptor`, `revoke`;
- de ce nu Spring Security (D5);
- ce s-a văzut la pasul 5.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 8: Commit**

```bash
git add server/src docs/postman docs/explicatii/autentificarea.md
git commit -m "Server: conturi, login cu token si interceptorul

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 3: Cursurile (tiparul 1, CRUD)

**Cine scrie:** Claude, ca exemplu explicat. E modelul pe care Tudor îl repetă în
task-urile 7, 8, 10 și 13.

**Files:**
- Delete: `server\src\main\java\aistudyhub\server\pkg\` (D33)
- Create: `course\Course.java`, `CourseRepository.java`, `CourseService.java`,
  `CourseController.java`, `CourseDto.java`, `CourseRequest.java`
- Create: `docs\explicatii\drumul-cererii.md`

**Interfaces:**
- Consumes: `User`, `UserRepository`, `AuthInterceptor.USER_ID`, `ApiException`.
- Produces:
  - `Course`: `id`, `user`, `name`, `description`, `createdAt`;
  - `CourseRepository`:
    `List<Course> findByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(Long userId, String name)`
    și `Optional<Course> findByIdAndUserId(Long id, Long userId)`;
  - `CourseService`: `List<CourseDto> list(Long userId, String search)`,
    `CourseDto create(Long userId, CourseRequest)`,
    `CourseDto update(Long userId, Long id, CourseRequest)`,
    `void delete(Long userId, Long id)` și `Course getOwned(Long userId, Long id)`.
    `getOwned` aruncă 404, cu `Cursul nu există`;
  - `record CourseDto(Long id, String name, String description, LocalDateTime createdAt)`;
  - `record CourseRequest(@NotBlank(message = "Numele e obligatoriu") @Size(max = 100) String name, @Size(max = 500) String description)`.
- Constructori: `CourseService(CourseRepository, UserRepository, Clock)`. Task 7 îl
  schimbă în `CourseService(CourseRepository, UserRepository, DocumentRepository, PdfStorage, Clock)`.

Fără test automat: CRUD-ul nu are logică (D18). Se verifică pe viu și în Postman.

- [ ] **Step 1: Șterge `pkg\` și scrie `course\`**

Endpoint-urile 1–4 din spec §5.2. `search` lipsă devine `""`. `POST` răspunde cu
201, `DELETE` cu 204. Ștergerea fișierelor PDF ale cursului vine în Task 7.

- [ ] **Step 2: Compilează**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 3: Verificarea pe viu**

Cu doi utilizatori, `ana` și `bob`:

1. Ana creează „SCD” și „Baze de date”. `GET /api/courses?search=scd` întoarce doar
   „SCD”, iar fără `search` le întoarce pe amândouă, în ordinea numelui.
2. `PUT` schimbă descrierea; `POST` cu `name` gol dă 400, cu
   `name: Numele e obligatoriu`.
3. Bob face `GET`, `PUT` și `DELETE` pe cursul Anei → 404, cu `Cursul nu există`.
4. Ana șterge „Baze de date” → 204.

- [ ] **Step 4: Postman**

Cererile `[CRUD 1]`–`[CRUD 4]`, în folderul „CRUD”, plus variabila de colecție
`courseId`, pusă de scriptul cererii `[CRUD 2]`.

- [ ] **Step 5: Explicația**

`docs/explicatii/drumul-cererii.md`. Pe înțeles: ghișeul (spec §6.1). Tehnic:

- `POST /api/courses`, pas cu pas, prin cele patru camere: interceptor,
  controller, service și repository;
- de ce DTO și nu entitatea: fișa, nu dosarul intern;
- cum se citește un nume de metodă derivată.

Apoi Claude i-o explică lui Tudor, cu cele patru întrebări din spec §11 puse pe
`PUT /courses/{id}`.

- [ ] **Step 6: Commit**

```bash
git add -A server/src docs
git commit -m "Server: cursurile, primul CRUD, iar pkg iese

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 4: Notificările live, pe WebSocket

**Cine scrie:** Claude. E o parte unică (spec §11).

**Files:**
- Create: `notification\Notification.java`, `NotificationType.java`,
  `NotificationRepository.java`, `NotificationService.java`
- Create: `websocket\SocketEvent.java`, `SocketRegistry.java`,
  `NotificationSocketHandler.java`, `TokenHandshakeInterceptor.java`,
  `config\WebSocketConfig.java`
- Create (test): `websocket\SocketRegistryTest.java`,
  `websocket\TokenHandshakeInterceptorTest.java`,
  `notification\NotificationServiceTest.java`
- Create: `docs\explicatii\websocket-si-notificari.md`

**Interfaces:**
- Consumes: `TokenService.findUserId`, `UserRepository`, `Clock`, `JsonMapper`.
- Produces:
  - `enum NotificationType`: `DOCUMENT_READY`, `DOCUMENT_FAILED`, `SUMMARY_READY`,
    `SUMMARY_FAILED`, `QUIZ_READY`, `QUIZ_FAILED` și `ATTEMPT_GRADED`, salvate, plus
    `CHAT_REPLY` și `CHAT_FAILED`, nesalvate. Fiecare are `boolean isSaved()` (D28);
  - `Notification`: `id`, `user`, `type`, `message`, `read` cu
    `@Column(name = "is_read")` (D27), `createdAt`;
  - `NotificationRepository extends JpaRepository<Notification, Long>`; metodele de
    listă vin în Task 8;
  - `NotificationService.notify(Long userId, NotificationType type, String message, Map<String, Object> data)`;
  - `record SocketEvent(String type, Long notificationId, String message, Map<String, Object> data, LocalDateTime createdAt)`;
  - `SocketRegistry`: `void add(Long userId, WebSocketSession s)`,
    `void remove(Long userId, String sessionId)`, `void send(Long userId, String json)`,
    `int count(Long userId)`;
  - adresa `/ws?token=`, cu originea permisă `appProperties.corsOrigin()`.
- Constructori: `SocketRegistry()`; `TokenHandshakeInterceptor(TokenService)`;
  `NotificationSocketHandler(SocketRegistry)`;
  `NotificationService(NotificationRepository, UserRepository, SocketRegistry, JsonMapper, Clock)`.

- [ ] **Step 1: Scrie testele care pică**

```java
class SocketRegistryTest {
    SocketRegistry registry = new SocketRegistry();
    WebSocketSession s1 = session("s1"), s2 = session("s2");   // mock-uri cu getId()

    @Test void bothSessionsOfAUserReceive()                   // add(5,s1), add(5,s2), send(5,"{}") → ambele sendMessage(new TextMessage("{}"))
    @Test void otherUsersDoNotReceive()                       // add(5,s1), send(6,"{}") → s1 nu primește
    @Test void failingSessionIsDroppedAndOthersStillReceive() // s1.sendMessage aruncă IOException → s2 primește, count(5) == 1
    @Test void removedSessionNoLongerReceives()               // remove(5,"s1") → count(5) == 0, s1 nu primește
    @Test void sendingToUserWithoutSessionsDoesNothing()      // send(9,"{}") fără excepție
}

class TokenHandshakeInterceptorTest {
    // MockHttpServletRequest cu requestURI "/ws" și queryString "token=abc", în ServletServerHttpRequest
    @Test void validTokenPutsUserIdInAttributes()      // findUserId("abc") = 5 → true, attributes.get("userId") == 5L
    @Test void missingOrInvalidTokenIsRejectedWith401() // fără token și cu "rau" → false, MockHttpServletResponse.getStatus() == 401
}

class NotificationServiceTest {
    // NotificationRepository, UserRepository, SocketRegistry mock-uite; JsonMapper.builder().build(); ceas fix
    @Test void savedTypeIsStoredAndSentWithItsId() {
        // save întoarce notificarea cu id 41
        service.notify(5L, NotificationType.QUIZ_READY, "Quiz-ul „Q” e gata.", Map.of("quizId", 7L));
        // verify(registry).send(eq(5L), json); json conține "\"type\":\"QUIZ_READY\"", "\"notificationId\":41", "\"quizId\":7"
    }
    @Test void chatReplyIsSentButNotStored()   // CHAT_REPLY → verify(repo, never()).save(any()); json conține "\"notificationId\":null"
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="SocketRegistryTest,TokenHandshakeInterceptorTest,NotificationServiceTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie `websocket\` și `notification\`**

- **`SocketRegistry`** ține `ConcurrentHashMap<Long, Map<String, WebSocketSession>>`.
  La trimitere, o sesiune care aruncă `IOException` sau `IllegalStateException` se
  scoate din hartă.
- **`NotificationSocketHandler`** extinde `TextWebSocketHandler`.
  - La conectare adaugă sesiunea învelită în
    `new ConcurrentWebSocketSessionDecorator(session, 5000, 65536)` (spec §6.4).
  - La închidere o scoate.
  - Mesajele primite de la client le ignoră.
- **`NotificationService.notify`:**
  1. salvează notificarea dacă `type.isSaved()`, cu `read = false`;
  2. construiește `SocketEvent`;
  3. îl scrie cu `JsonMapper`;
  4. îl trimite prin `SocketRegistry.send`.

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Verificarea pe viu**

- Fără token, `curl -i -N --max-time 3 -H "Connection: Upgrade" -H "Upgrade: websocket" -H "Sec-WebSocket-Version: 13" -H "Sec-WebSocket-Key: SGVsbG8sIHdvcmxkIQ==" "http://localhost:8083/ws"`
  răspunde cu `401`.
- Cu `?token=<token valid>`, răspunde cu `101 Switching Protocols`.

- [ ] **Step 6: Explicația**

`docs/explicatii/websocket-si-notificari.md`. Pe înțeles: apelul telefonic față de
scrisoare, legat de `ServerSimplu` din laborator (spec §6.4). Tehnic:

- verificarea token-ului la conectare;
- harta `userId → conexiuni`;
- de ce decoratorul, adică două fire care trimit deodată;
- forma unui `SocketEvent`.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 7: Commit**

```bash
git add server/src docs/explicatii/websocket-si-notificari.md
git commit -m "Server: notificarile si canalul WebSocket

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 5: AI-ul fals și limita de text

**Cine scrie:** Claude. Priza din spec §6.5, cu aparatul de test băgat în ea.

**Files:**
- Create: `ai\AiClient.java`, `ChatRole.java`, `ChatTurn.java`, `GeneratedQuestion.java`,
  `AiException.java`, `TextLimiter.java`, `LimitedText.java`, `FakeAiClient.java`
- Create (test): `ai\TextLimiterTest.java`, `ai\FakeAiClientTest.java`

**Interfaces:**
- Consumes: `AppProperties.ai()`.
- Produces:
  - `AiClient`, exact cum e în spec §6.5;
  - `enum ChatRole { USER, AI }`;
  - `record ChatTurn(ChatRole role, String content)`;
  - `record GeneratedQuestion(String text, String optionA, String optionB, String optionC, String optionD, String correctOption, String explanation)`;
  - `AiException extends RuntimeException`, cu constructorii `(String)` și
    `(String, Throwable)`;
  - `TextLimiter`: `LimitedText limit(String text)`;
  - `record LimitedText(String text, int originalLength)`, cu `boolean truncated()`;
  - `FakeAiClient`, cu
    `@ConditionalOnProperty(name = "app.ai.provider", havingValue = "fake", matchIfMissing = true)`.
    `modelName()` întoarce `"fals"`.
- Constructori: `TextLimiter(AppProperties)`; `FakeAiClient(AppProperties)`.

- [ ] **Step 1: Scrie testele care pică**

```java
class TextLimiterTest {
    TextLimiter limiter = new TextLimiter(TestProperties.withMaxChars(20));

    @Test void shortTextIsUnchanged()               // "abc" → ("abc", 3), truncated() == false
    @Test void textExactlyAtLimitIsUnchanged()      // 20 de caractere → neschimbat
    @Test void cutKeepsAWholeWordEndingAtTheLimit() // "alfa beta gama delta epsilon" → "alfa beta gama delta", originalLength 28
    @Test void cutBacksOffToTheLastSpace()          // "alfa beta gama deltaepsilon" → "alfa beta gama", originalLength 27
    @Test void textWithoutSpacesIsCutHard()         // "abcdefghijklmnopqrstuvwxyz" → "abcdefghijklmnopqrst"
}

class FakeAiClientTest {
    FakeAiClient ai = new FakeAiClient(TestProperties.defaults());   // întârziere 0

    @Test void quizHasRequestedCountAndRotatesCorrectOption()  // generateQuiz("Un text.", 6) → 6 întrebări, corecte A,B,C,D,A,B; textele încep cu "[AI fals]"
    @Test void summaryAndAnswerAreMarked()                     // summarize(...) și answer(...) încep cu "[AI fals]"
    @Test void markerTextSimulatesFailure()                    // text cu "EROARE-AI" → AiException la summarize, answer și generateQuiz
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="TextLimiterTest,FakeAiClientTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie `ai\`**

**Regula tăieturii din `TextLimiter`:**

- se ia prefixul de `maxChars` caractere;
- dacă primul caracter de după prefix nu e spațiu alb și prefixul conține un spațiu,
  se taie la ultimul spațiu;
- spațiile de la final se scot.

**`FakeAiClient`:**

- doarme `fakeDelayMs`;
- aruncă `AiException("[AI fals] eșec simulat")` dacă textul conține `EROARE-AI`
  (D45);
- întoarce, după caz:
  - la rezumat, `"[AI fals] Rezumat: "` urmat de primele 200 de caractere;
  - la răspuns, `"[AI fals] Ai întrebat: „<întrebarea>”."`;
  - la quiz, întrebarea i are textul
    `"[AI fals] Întrebarea <i> din document"`, variantele
    `"Varianta A"`–`"Varianta D"`, răspunsul corect `"ABCD".charAt((i - 1) % 4)` și
    explicația `"[AI fals] Răspunsul corect e <X>."`.

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Commit**

```bash
git add server/src
git commit -m "Server: interfata AiClient, AI-ul fals si limita de text

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 6: Upload-ul și procesarea în fundal (tiparul 2)

**Cine scrie:** Claude, ca exemplu explicat. E și partea unică cu PDF-ul. Tudor face
doar cele trei PDF-uri de test, la pasul 1.

**Files:**
- Create: `document\Document.java`, `DocumentRepository.java`, `DocumentService.java`,
  `DocumentController.java`, `DocumentProcessor.java`, `PdfStorage.java`,
  `PdfTextExtractor.java`, `ExtractedPdf.java`, `PdfExtractionException.java`,
  `DocumentDto.java`, `config\AsyncConfig.java`
- Create (test): `PdfFixtures.java`, `document\PdfTextExtractorTest.java`,
  `document\DocumentServiceUploadTest.java`, `document\DocumentProcessorTest.java`
- Create: `docs\pdf-test\text.pdf`, `scanat.pdf`, `eroare-ai.pdf`,
  `docs\explicatii\lucrul-in-fundal.md`

**Interfaces:**
- Consumes: `CourseService.getOwned`, `NotificationService.notify`, `TextLimiter`
  (Task 5), `AppProperties`, `Clock`.
- Produces:
  - `Document`: `id`, `course`, `title`, `originalFilename`, `storedPath`, `status`,
    `pageCount`, `extractedText`, `errorMessage`, `uploadedAt`;
  - `DocumentRepository`: `Optional<Document> findByIdAndCourseUserId(Long id, Long userId)`;
  - `DocumentService`:
    - `DocumentDto upload(Long userId, Long courseId, MultipartFile file, String title)`;
    - `Document getOwned(Long userId, Long id)`, care aruncă 404 cu
      `Documentul nu există`;
    - `Document getReady(Long userId, Long id)`, care aruncă 409 cu
      `Documentul nu e încă gata`;
  - `DocumentProcessor`: `@Async void process(Long documentId)`;
  - `PdfStorage`: `String save(MultipartFile)`, care întoarce `<uuid>.pdf`;
    `Path resolve(String storedPath)`; `void delete(String storedPath)`, care tace
    dacă fișierul lipsește;
  - `PdfTextExtractor`: `ExtractedPdf extract(Path pdf)`, care aruncă
    `PdfExtractionException`. Pragul e `MIN_TEXT_CHARS = 100`;
  - `record ExtractedPdf(String text, int pageCount)`;
  - `record DocumentDto(Long id, Long courseId, String courseName, String title, String originalFilename, ProcessingStatus status, Integer pageCount, String errorMessage, LocalDateTime uploadedAt)`;
  - `AsyncConfig`: `@EnableAsync` și bean-ul `taskExecutor`, un
    `ThreadPoolTaskExecutor` cu 2 fire și prefixul `fundal-`;
  - în teste: `PdfFixtures.textPdf(String... pages)`, `blankPdf()`,
    `encryptedPdf(String text)`, toate întorc `byte[]`, cu Helvetica și text ASCII;
    plus `Fixtures.course(Long id, User u)` și
    `Fixtures.document(Long id, Course c, String title, ProcessingStatus s, String text)`.
- Constructori: `PdfStorage(AppProperties)`; `PdfTextExtractor()`;
  `DocumentService(DocumentRepository, CourseService, PdfStorage, TextLimiter, Clock)`,
  cu `TextLimiter` deja aici, pentru `get` din Task 7;
  `DocumentProcessor(DocumentRepository, PdfTextExtractor, PdfStorage, NotificationService)`.

- [ ] **Step 1: Tudor face cele trei PDF-uri de test**

1. Deschizi Notepad și scrii textul de mai jos. Apoi **File → Print**, alegi
   **Microsoft Print to PDF** și salvezi ca `docs\pdf-test\text.pdf`.

   > Sisteme distribuite. Un socket este capatul unei conexiuni intre doua
   > programe. Serverul asculta pe un port, iar clientul se conecteaza la el.
   > Un server multifir porneste cate un fir pentru fiecare client.

2. Deschizi un Notepad gol și printezi la fel, ca `docs\pdf-test\scanat.pdf`.
3. Pui în Notepad textul de la 1 plus, pe ultimul rând, `EROARE-AI`, și printezi ca
   `docs\pdf-test\eroare-ai.pdf`.

- [ ] **Step 2: Scrie testele care pică**

```java
class PdfTextExtractorTest {
    @TempDir Path dir;
    PdfTextExtractor extractor = new PdfTextExtractor();

    @Test void textPdfGivesTextAndPageCount()   // textPdf(2 pagini cu text de ~120 de caractere, cu "Sisteme distribuite") → pageCount 2, text conține "Sisteme distribuite"
    @Test void pdfWithLittleTextLooksScanned()  // blankPdf() → PdfExtractionException "PDF-ul pare scanat"
    @Test void encryptedPdfIsReported()         // encryptedPdf("...") → "PDF-ul e protejat cu parolă"
    @Test void corruptPdfIsReported()           // octeții "%PDF-1.7 stricat" → "PDF-ul nu poate fi citit"
}

class DocumentServiceUploadTest {
    // CourseService, DocumentRepository, PdfStorage mock-uite; ceas fix 2026-11-02T10:00; save întoarce argumentul cu id 3
    @Test void uploadSavesProcessingDocumentWithDefaultTitle()  // "Curs 3.PDF", title null → titlul "Curs 3", PROCESSING, storedPath din storage, uploadedAt la ora ceasului
    @Test void nonPdfIsRejected()                               // octeții "hello" → 400 "Fișierul nu e PDF", storage.save niciodată
    @Test void emptyFileIsRejected()                            // 0 octeți → 400 "Alege un fișier PDF"
    @Test void titleOver200CharsIsRejected()                    // 201 caractere → 400 "Titlul are maximum 200 de caractere"
    @Test void courseOfAnotherUserGives404()                    // getOwned aruncă 404 → se propagă, storage.save niciodată
}

class DocumentProcessorTest {
    // DocumentRepository, PdfTextExtractor, PdfStorage, NotificationService mock-uite
    // documentul 3, titlul "Curs 3", cursul 2, utilizatorul 5, PROCESSING
    @Test void readyDocumentGetsTextAndNotification()
        // extract → ExtractedPdf("text", 4) → READY, extractedText "text", pageCount 4;
        // notify(5L, DOCUMENT_READY, "Documentul „Curs 3” e gata.", Map.of("documentId", 3L, "courseId", 2L))
    @Test void scannedPdfFailsWithItsMessage()
        // PdfExtractionException("PDF-ul pare scanat") → FAILED, errorMessage "PDF-ul pare scanat";
        // notify(5L, DOCUMENT_FAILED, "Documentul „Curs 3” n-a putut fi procesat: PDF-ul pare scanat", aceeași hartă)
    @Test void unexpectedErrorStillEndsInFailed()
        // RuntimeException → FAILED, errorMessage "Eroare neașteptată la procesare", DOCUMENT_FAILED
    @Test void deletedDocumentIsIgnored()
        // findById gol → nici save, nici notify
}
```

- [ ] **Step 3: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="PdfTextExtractorTest,DocumentServiceUploadTest,DocumentProcessorTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 4: Scrie `document\` și `AsyncConfig`**

- **`PdfTextExtractor`:**
  - citește cu `Loader.loadPDF(File)`;
  - `InvalidPasswordException` înseamnă „PDF-ul e protejat cu parolă”;
  - orice altă `IOException` înseamnă „PDF-ul nu poate fi citit”;
  - textul vine din `PDFTextStripper`; dacă `text.strip().length() < 100`, „PDF-ul
    pare scanat”.
- **`DocumentService.upload`:**
  - verifică întâi fișierul gol, apoi primii 5 octeți, care trebuie să fie `%PDF-`;
  - titlul implicit e numele original fără `.pdf`, la orice combinație de litere
    mari și mici;
  - salvează fișierul prin `PdfStorage`, apoi rândul.
- **`DocumentController`:** `POST /api/courses/{courseId}/documents`, cu
  `consumes = multipart/form-data`, `@RequestParam("file")` și `title` opțional.
  Răspunde cu 202, după ce cheamă `documentProcessor.process(dto.id())` (D40).

- [ ] **Step 5: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Verificarea pe viu, `text.pdf`**

Cu un client WebSocket deschis pentru Ana, de exemplu un `curl` lăsat în fundal,
sau Postman, urci `text.pdf` în cursul „SCD”.
Expected: 202, cu `"status":"PROCESSING"`. În 1–2 secunde, WebSocket-ul primește
`DOCUMENT_READY`, iar `SELECT status, page_count FROM documents` dă `READY 1`. În
`server/uploads/` apare un fișier `<uuid>.pdf`.

- [ ] **Step 7: Verificarea pe viu, `scanat.pdf`**

Expected: `DOCUMENT_FAILED`, cu „PDF-ul pare scanat”.

- [ ] **Step 8: Verificarea pe viu, un fișier care nu e PDF**

Urci un `.txt`.
Expected: 400, `Fișierul nu e PDF`.

- [ ] **Step 9: Verificarea pe viu, fișierul prea mare**

Run: `head -c 21000000 /dev/zero > /tmp/mare.pdf` și îl urci.
Expected: 413, cu `{"status":413,"message":"Fișierul depășește 20 MB"}`, nu o
eroare de conexiune.

- [ ] **Step 10: Postman**

`[complex 1] Upload PDF`, cu `form-data` și variabila `documentId`, pusă din
răspuns.

- [ ] **Step 11: Explicația**

`docs/explicatii/lucrul-in-fundal.md`. Pe înțeles: chelnerul și bucătarul, legați de
`ServerMultifir` și `TratareClient` (spec §6.3). Tehnic:

- drumul complet al unui upload, de la 202 la `DOCUMENT_READY`;
- de ce `@Async` stă în altă clasă;
- de ce lucrul pornește din controller, după salvare (D40);
- de ce orice excepție duce la `FAILED`.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 12: Commit**

```bash
git add server/src docs/pdf-test docs/explicatii/lucrul-in-fundal.md docs/postman
git commit -m "Server: upload PDF cu extragerea textului in fundal

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 7: Documentele: listă, detaliu și ștergere

**Cine scrie:** Tudor, ca repetiție a Task 3. Claude scrie testul.

**Files:**
- Modify: `DocumentRepository`, `DocumentService`, `DocumentController`,
  `CourseService.delete`
- Create: `document\DocumentDetailDto.java`
- Create (test, Claude): `document\DocumentDeleteTest.java`

**Interfaces:**
- Consumes: `TextLimiter`, `PdfStorage`, `DocumentService.getOwned` (Task 6).
- Produces:
  - `DocumentRepository`:
    `@Query List<Document> search(Long userId, Long courseId, ProcessingStatus status, String search)`,
    unde parametrii goi se ignoră, iar ordinea e `uploadedAt` descrescător;
    `@Query("select d.storedPath from Document d where d.course.id = :courseId") List<String> findStoredPathsByCourseId(Long courseId)`;
  - `DocumentService`: `List<DocumentDto> list(Long userId, Long courseId, ProcessingStatus status, String search)`,
    `DocumentDetailDto get(Long userId, Long id)`, `void delete(Long userId, Long id)`;
  - `record DocumentDetailDto(...)`, cu toate câmpurile din `DocumentDto` plus
    `int textLength` și `int aiChars`. `aiChars` e lungimea lui
    `textLimiter.limit(text).text()`, iar pentru un text gol e 0.

- [ ] **Step 1: Claude scrie testul care pică și îl comite**

```java
class DocumentDeleteTest {
    // DocumentRepository, PdfStorage, CourseService, CourseRepository mock-uite
    @Test void deletingADocumentRemovesTheRowThenTheFile()   // inOrder: repo.delete(doc), apoi storage.delete("abc.pdf")
    @Test void deletingAnotherUsersDocumentGives404()        // findByIdAndCourseUserId gol → 404 "Documentul nu există", storage neatins
    @Test void deletingACourseRemovesTheFilesOfItsDocuments() // CourseService.delete → courseRepo.delete, apoi storage.delete("a.pdf") și ("b.pdf")
}
```

Commit: `Teste pentru stergerea documentelor`, cu `Co-Authored-By`.

- [ ] **Step 2: Tudor scrie codul**

Indicii, fără soluție:

- endpoint-urile 5–7 din spec §5.2 urmează exact tiparul din `CourseController`;
- `delete` nu are `@Transactional`: rândul se șterge în tranzacția lui
  `repository.delete`, apoi fișierul (D39, spec §4.3);
- query-ul `search` are forma `(:courseId is null or d.course.id = :courseId)`
  pentru fiecare filtru.

- [ ] **Step 3: Rulează testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 4: Verificarea în Postman, făcută de Tudor**

Cererile `[CRUD 5]`–`[CRUD 7]` sînt adăugate și exportate.
Expected:

- `GET /api/documents?status=FAILED` întoarce doar `scanat.pdf`;
- `GET /api/documents/{id}` pentru `text.pdf` are `textLength` > 0 și `aiChars`
  egal cu `textLength`, fiindcă textul e sub limită;
- `DELETE` dă 204, iar fișierul dispare din `server/uploads/`.

- [ ] **Step 5: Review, explicare, commit**

Claude revizuiește fără să rescrie. Tudor răspunde la cele patru întrebări pentru
`GET /documents`. Commit-ul lui Tudor, apoi `git push`.

---

### Task 8: Notificările: listă și citire

**Cine scrie:** Tudor, ca repetiție a Task 3.

**Files:**
- Modify: `NotificationRepository`, `NotificationService`
- Create: `notification\NotificationController.java`, `NotificationDto.java`

**Interfaces:**
- Produces:
  - `NotificationRepository`: `List<Notification> findTop50ByUserIdOrderByCreatedAtDescIdDesc(Long)`,
    `List<Notification> findTop50ByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(Long)`
    și `Optional<Notification> findByIdAndUserId(Long, Long)`;
  - `NotificationService`: `List<NotificationDto> list(Long userId, Boolean unread)`
    și `void markRead(Long userId, Long id)`. Notificarea altcuiva dă 404, cu
    `Notificarea nu există`;
  - `record NotificationDto(Long id, NotificationType type, String message, boolean read, LocalDateTime createdAt)`.

- [ ] **Step 1: Tudor scrie codul**

Endpoint-urile 17 și 18 din spec §5.2. `PUT` răspunde cu 204. `unread` lipsă înseamnă
toate notificările.

- [ ] **Step 2: Verificarea în Postman, făcută de Tudor**

Cererile `[CRUD 17]` și `[CRUD 18]`.
Expected:

- notificările din Task 6 apar cu `read: false`;
- după `PUT`, `?unread=true` nu o mai conține;
- `PUT` pe un id inexistent dă 404.

- [ ] **Step 3: Review, explicare, commit**

Ca la Task 7, pasul 5.

---

### Task 9: Rezumatele (repetiția tiparului 2)

**Cine scrie:** Tudor, ca repetiție a Task 6. Claude scrie testul.

**Files:**
- Create: `summary\Summary.java`, `SummaryRepository.java`, `SummaryService.java`,
  `SummaryWorker.java`, `SummaryController.java`, `SummaryDto.java`
- Create (test, Claude): `summary\SummaryWorkerTest.java`; în `Fixtures`,
  `summary(Long id, Document d)`

**Interfaces:**
- Consumes: `DocumentService.getOwned` și `getReady`, `AiClient`, `TextLimiter`,
  `NotificationService`.
- Produces:
  - `Summary`: `id`, `document`, `content` (`@Lob`), `modelName`, `status`, `createdAt`;
  - `SummaryRepository`: `List<Summary> findByDocumentIdOrderByCreatedAtDescIdDesc(Long)`;
  - `SummaryService`: `SummaryDto create(Long userId, Long documentId)` și
    `List<SummaryDto> list(Long userId, Long documentId)`;
  - `SummaryWorker`: `@Async void summarize(Long summaryId)`;
  - `record SummaryDto(Long id, String content, String modelName, ProcessingStatus status, LocalDateTime createdAt)`.
- Constructori: `SummaryService(SummaryRepository, DocumentService, Clock)`;
  `SummaryWorker(SummaryRepository, AiClient, TextLimiter, NotificationService)`.

- [ ] **Step 1: Claude scrie testul care pică și îl comite**

```java
class SummaryWorkerTest {
    // rezumatul 9, PROCESSING, al documentului 3 "Curs 3" (cursul 2, utilizatorul 5, textul "abc")
    @Test void successfulSummaryIsReadyWithModelAndNotified()
        // ai.summarize("abc") → "Rezumat", modelName "fals" → READY, content "Rezumat", modelName "fals";
        // notify(5L, SUMMARY_READY, "Rezumatul pentru „Curs 3” e gata.", Map.of("documentId", 3L, "summaryId", 9L))
    @Test void aiFailureMarksFailedAndNotifies()
        // AiException → FAILED, content null; notify(5L, SUMMARY_FAILED, "Rezumatul pentru „Curs 3” a eșuat.", aceeași hartă)
    @Test void textIsLimitedBeforeAi()
        // TestProperties.withMaxChars(20), text de 100 de caractere → summarize primește ≤ 20 de caractere
    @Test void deletedSummaryIsIgnored()
}
```

- [ ] **Step 2: Tudor scrie codul**

Indicii:

- `POST /api/documents/{id}/summaries` (complex 2) urmează tiparul upload-ului:
  service-ul salvează rândul `PROCESSING`, controller-ul pornește worker-ul și
  răspunde cu 202;
- documentul care nu e `READY` dă 409, prin `getReady`;
- `GET /api/documents/{id}/summaries` (CRUD 8) întoarce și rezumatele `FAILED` (D24).

- [ ] **Step 3: Rulează testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 4: Verificarea în Postman, făcută de Tudor**

Cererile `[CRUD 8]` și `[complex 2] Rezumat`.
Expected:

- pe `text.pdf`, 202, apoi `SUMMARY_READY` pe WebSocket;
- pe `eroare-ai.pdf`, `SUMMARY_FAILED`;
- pe `scanat.pdf`, 409;
- lista arată rezumatele, inclusiv pe cel eșuat.

- [ ] **Step 5: Review, explicare, commit**

Tudor explică înapoi pe `POST /documents/{id}/summaries`, inclusiv pe ce fir rulează
fiecare bucată. Commit-ul lui, apoi `git push`.

---

### Task 10: Conversațiile

**Cine scrie:** Tudor, ca repetiție a Task 3.

**Files:**
- Create: `conversation\Conversation.java`, `ChatMessage.java`,
  `ConversationRepository.java`, `ChatMessageRepository.java`,
  `ConversationService.java`, `ConversationController.java`, `ConversationDto.java`,
  `ConversationDetailDto.java`, `ChatMessageDto.java`, `CreateConversationRequest.java`
- În `Fixtures`, adaugă `conversation(Long id, User u, Document d)` și
  `message(Long id, Conversation c, ChatRole role, String content)`

**Interfaces:**
- Consumes: `DocumentService.getReady`, `ChatRole`, `Clock`.
- Produces:
  - `Conversation`: `id`, `user`, `document`, `title`, `createdAt`;
  - `ChatMessage`: `id`, `conversation`, `role`, `content` (`@Lob`), `createdAt`;
  - `ConversationRepository`: `Optional<Conversation> findByIdAndUserId(Long, Long)`,
    `List<Conversation> findByUserIdOrderByCreatedAtDescIdDesc(Long)`,
    `List<Conversation> findByUserIdAndDocumentIdOrderByCreatedAtDescIdDesc(Long, Long)`;
  - `ChatMessageRepository`: `List<ChatMessage> findByConversationIdOrderByIdAsc(Long)`;
  - `ConversationService`: `ConversationDto create(Long userId, Long documentId, CreateConversationRequest)`,
    `list(Long userId, Long documentId)`, `ConversationDetailDto get(Long userId, Long id)`,
    `void delete(Long userId, Long id)` și `Conversation getOwned(Long userId, Long id)`.
    `getOwned` aruncă 404, cu `Conversația nu există`;
  - `record CreateConversationRequest(@Size(max = 100) String title)`. Titlul gol devine
    `"Conversație din " + DateTimeFormatter.ofPattern("dd.MM, HH:mm")`;
  - `record ConversationDto(Long id, Long documentId, String documentTitle, String title, LocalDateTime createdAt)`;
  - `record ChatMessageDto(Long id, ChatRole role, String content, LocalDateTime createdAt)`,
    cu `static from(ChatMessage)`;
  - `record ConversationDetailDto(Long id, Long documentId, String documentTitle, String title, LocalDateTime createdAt, List<ChatMessageDto> messages)`.
- Constructori: `ConversationService(ConversationRepository, ChatMessageRepository, DocumentService, UserRepository, Clock)`.

- [ ] **Step 1: Tudor scrie codul**

Endpoint-urile 9–12 din spec §5.2. Conversația pe un document care nu e `READY` dă
409.

- [ ] **Step 2: Verificarea în Postman, făcută de Tudor**

Cererile `[CRUD 9]`–`[CRUD 12]` și variabila `conversationId`.
Expected:

- pe `text.pdf`, conversația se creează cu titlul implicit;
- pe `scanat.pdf` dă 409;
- conversația lui Bob, cerută de Ana, dă 404.

- [ ] **Step 3: Review, explicare, commit**

Ca la Task 7, pasul 5.

---

### Task 11: Chat-ul

**Cine scrie:** Tudor, ca a doua repetiție a tiparului 2. Claude scrie testul.

**Files:**
- Modify: `ConversationService`, `ConversationController`
- Create: `conversation\ChatWorker.java`, `AskRequest.java`
- Create (test, Claude): `conversation\ChatWorkerTest.java`

**Interfaces:**
- Consumes: `AiClient`, `TextLimiter`, `NotificationService`, `AppProperties.ai().chatHistory()`.
- Produces:
  - `record AskRequest(@NotBlank @Size(max = 2000) String content)`;
  - `ConversationService`: `ChatMessageDto ask(Long userId, Long conversationId, AskRequest)`;
  - `ChatWorker`: `@Async void reply(Long conversationId, Long userMessageId)` (D46).
- Constructori: `ChatWorker(ConversationRepository, ChatMessageRepository, AiClient, TextLimiter, NotificationService, AppProperties, Clock)`.

- [ ] **Step 1: Claude scrie testul care pică și îl comite**

```java
class ChatWorkerTest {
    // conversația 4 a utilizatorului 5, pe un document cu textul "abc"; chatHistory 10
    // mesajele 1–15 alternează USER/AI, 16 e USER "Ce e un socket?", 17 e USER "Altceva" (trimis imediat după)
    @Test void historyIsTheLast10MessagesBeforeTheQuestion()
        // reply(4L, 16L) → ai.answer("abc", turns, "Ce e un socket?"); turns = mesajele 6–15, în ordine, fără 16 și 17
    @Test void answerIsSavedAsAiMessageAndSentLive()
        // ai.answer → "Un socket e un capăt." → se salvează ChatMessage cu role AI și acest content;
        // notify(5L, CHAT_REPLY, "AI-ul a răspuns.", data) cu data.get("conversationId") == 4L și data.get("message") un ChatMessageDto cu role AI
    @Test void aiFailureSendsChatFailedAndSavesNothing()
        // AiException → niciun save; notify(5L, CHAT_FAILED, "AI-ul n-a răspuns, scrie din nou.", Map.of("conversationId", 4L))
    @Test void deletedConversationIsIgnored()
}
```

- [ ] **Step 2: Tudor scrie codul**

Indicii:

- `POST /api/conversations/{id}/messages` (complex 3) salvează mesajul `USER` și
  răspunde cu 202 și `ChatMessageDto`;
- controller-ul cheamă apoi `chatWorker.reply(id, dto.id())`;
- worker-ul ia mesajele cu `findByConversationIdOrderByIdAsc` și păstrează doar
  ultimele `chatHistory` cu id mai mic decât întrebarea.

- [ ] **Step 3: Rulează testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 4: Verificarea în Postman, făcută de Tudor**

Cererea `[complex 3] Întrebare în chat`.
Expected:

- 202, apoi `CHAT_REPLY` pe WebSocket, cu textul „[AI fals] Ai întrebat: …”;
- `GET /api/conversations/{id}` arată ambele mesaje;
- `content` gol dă 400.

- [ ] **Step 5: Review, explicare, commit**

Ca la Task 9, pasul 5.

---

### Task 12: Generarea quiz-ului

**Cine scrie:** Claude, ca exemplu explicat. E cel mai greu dintre cele patru lucruri
din fundal: validare, reîncercare și tranzacție.

**Files:**
- Create: `quiz\Quiz.java`, `Question.java`, `QuizRepository.java`,
  `QuestionRepository.java`, `QuizValidator.java`, `InvalidQuizException.java`,
  `QuizService.java`, `QuizWorker.java`, `QuizController.java`, `QuizDto.java`,
  `CreateQuizRequest.java`
- Create (test): `quiz\QuizValidatorTest.java`, `quiz\QuizWorkerTest.java`; în
  `Fixtures`, `quiz(Long id, Document d, String title, ProcessingStatus s)` și
  `question(Long id, Quiz q, String correct)`
- Create: `docs\explicatii\quiz-ul-generat.md`

**Interfaces:**
- Consumes: `DocumentService.getReady`, `AiClient`, `TextLimiter`, `NotificationService`.
- Produces:
  - `Quiz`: `id`, `document`, `title`, `status`, `createdAt`;
  - `Question`: `id`, `quiz`, `text` (`length = 1000`), `optionA`–`optionD`
    (`length = 500`), `correctOption` (`length = 1`), `explanation` (`length = 1000`);
  - `QuizRepository`: `Optional<Quiz> findByIdAndDocumentCourseUserId(Long, Long)`;
  - `QuestionRepository`: `List<Question> findByQuizIdOrderByIdAsc(Long)` și
    `long countByQuizId(Long)`;
  - `QuizValidator`: `List<GeneratedQuestion> validate(List<GeneratedQuestion> questions, int expectedCount)`,
    care aruncă `InvalidQuizException` și întoarce întrebările curățate;
  - `record CreateQuizRequest(@Min(3) @Max(10) Integer questionCount, @Size(max = 200) String title)`.
    `null` devine 5, iar titlul gol devine `"Quiz: " + titlul documentului`;
  - `QuizService`: `QuizDto create(Long userId, Long documentId, CreateQuizRequest)`,
    `@Transactional void completeGeneration(Long quizId, List<GeneratedQuestion> questions)`,
    `void markFailed(Long quizId)` și `Quiz getOwned(Long userId, Long id)`.
    `getOwned` aruncă 404, cu `Quiz-ul nu există`;
  - `QuizWorker`: `@Async void generate(Long quizId, int questionCount)`;
  - `record QuizDto(Long id, Long documentId, String documentTitle, Long courseId, String courseName, String title, ProcessingStatus status, long questionCount, LocalDateTime createdAt)`.
- Constructori: `QuizValidator()`;
  `QuizService(QuizRepository, QuestionRepository, DocumentService, Clock)`;
  `QuizWorker(QuizRepository, AiClient, TextLimiter, QuizValidator, QuizService, NotificationService)`.

- [ ] **Step 1: Scrie testele care pică**

```java
class QuizValidatorTest {
    QuizValidator validator = new QuizValidator();
    // valid(n) → n întrebări corecte

    @Test void acceptsExactCountAndCleansValues()      // correctOption " b " → "B"; textele cu spații la capete → tăiate
    @Test void rejectsWrongCount()                     // 4 în loc de 5 → InvalidQuizException, mesajul conține "5"
    @Test void rejectsBlankTextOptionOrExplanation()   // câte un câmp gol pe rând → InvalidQuizException
    @Test void rejectsCorrectOptionOutsideAtoD()       // "E", "", null → InvalidQuizException
    @Test void rejectsMissingList()                    // null → InvalidQuizException
}

class QuizWorkerTest {
    // quiz-ul 7 "Quiz: Curs 3", PROCESSING, al documentului 3 (utilizatorul 5); QuizValidator adevărat; QuizService mock
    @Test void validFirstTimeIsSaved()
        // 5 valide → completeGeneration(7L, lista curățată) o dată;
        // notify(5L, QUIZ_READY, "Quiz-ul „Quiz: Curs 3” e gata.", Map.of("documentId", 3L, "quizId", 7L))
    @Test void invalidThenValidRetriesOnce()        // întâi 4, apoi 5 → generateQuiz de 2 ori, completeGeneration o dată
    @Test void invalidTwiceFails()
        // de două ori 4 → markFailed(7L); notify(5L, QUIZ_FAILED, "Quiz-ul „Quiz: Curs 3” n-a putut fi generat.", aceeași hartă);
        // generateQuiz exact de 2 ori
    @Test void aiExceptionCountsAsAFailedTry()      // AiException, apoi 5 valide → completeGeneration o dată
    @Test void unexpectedErrorEndsInFailed()        // RuntimeException din completeGeneration → markFailed(7L), QUIZ_FAILED
    @Test void deletedQuizIsIgnored()
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="QuizValidatorTest,QuizWorkerTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie `quiz\`**

- **`completeGeneration`** salvează întrebările și trece quiz-ul pe `READY`, în
  aceeași tranzacție.
- **`QuizController`:** `POST /api/documents/{id}/quizzes` (complex 4), cu corpul
  opțional. Răspunde cu 202, după ce cheamă `quizWorker.generate(dto.id(), n)`.

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Verificarea pe viu**

1. Pe `text.pdf`, cu `questionCount` 6 → 202, apoi `QUIZ_READY`, iar `questions`
   are 6 rânduri.
2. Pe `eroare-ai.pdf` → `QUIZ_FAILED`.
3. `questionCount` 2 sau 11 → 400.
4. Pe `scanat.pdf` → 409.

- [ ] **Step 6: Postman și explicația**

Cererea `[complex 4] Quiz generat`, cu variabila `quizId`.

`docs/explicatii/quiz-ul-generat.md` explică:

- de ce nu ne încredem în ce vine de la AI: validatorul;
- reîncercarea, o singură dată;
- de ce tranzacția: ori toate întrebările plus `READY`, ori nimic;
- cum se schimbă doar implementarea `AiClient` la faza 4.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 7: Commit**

```bash
git add server/src docs
git commit -m "Server: quiz generat de AI, validat, cu o reincercare

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 13: Quiz-urile: listă, detaliu fără barem, ștergere

**Cine scrie:** Tudor, ca repetiție a Task 3. Claude scrie testul.

**Files:**
- Modify: `QuizRepository`, `QuizService`, `QuizController`
- Create: `quiz\QuizDetailDto.java`, `QuestionDto.java`
- Create (test, Claude): `quiz\QuestionDtoTest.java`

**Interfaces:**
- Produces:
  - `QuizRepository`: `@Query List<Quiz> search(Long userId, Long courseId, Long documentId, String search)`,
    cu ordinea `createdAt` descrescător;
  - `QuizService`: `List<QuizDto> list(Long userId, Long courseId, Long documentId, String search)`,
    `QuizDetailDto get(Long userId, Long id)` și `void delete(Long userId, Long id)`;
  - `record QuestionDto(Long id, String text, String optionA, String optionB, String optionC, String optionD)`;
  - `record QuizDetailDto(Long id, Long documentId, String documentTitle, Long courseId, String courseName, String title, ProcessingStatus status, List<QuestionDto> questions, LocalDateTime createdAt)`.

- [ ] **Step 1: Claude scrie testul care pică și îl comite**

```java
class QuestionDtoTest {
    @Test void questionSentToTheClientHasNoAnswerKey() {   // D17
        assertThat(Arrays.stream(QuestionDto.class.getRecordComponents()).map(RecordComponent::getName))
            .containsExactly("id", "text", "optionA", "optionB", "optionC", "optionD");
    }
}
```

- [ ] **Step 2: Tudor scrie codul**

Endpoint-urile 13–15 din spec §5.2.

- [ ] **Step 3: Verificarea în Postman, făcută de Tudor**

Cererile `[CRUD 13]`–`[CRUD 15]`.
Expected:

- `GET /api/quizzes/{id}` nu conține nicăieri `correctOption` și nici `explanation`;
- `?search=curs` găsește quiz-ul;
- quiz-ul lui Bob dă 404.

- [ ] **Step 4: Review, explicare, commit**

Ca la Task 7, pasul 5.

---

### Task 14: Încercările și notarea (tiparul 4)

**Cine scrie:**
- **Notarea și `POST /quizzes/{id}/attempts`:** Claude, ca exemplu explicat.
- **`GET /attempts`:** Tudor, ca repetiție.

**Files:**
- Create: `attempt\QuizAttempt.java`, `AttemptAnswer.java`,
  `QuizAttemptRepository.java`, `AttemptAnswerRepository.java`, `Grader.java`,
  `GradedAttempt.java`, `GradedAnswer.java`, `AttemptService.java`,
  `AttemptController.java`, `SubmitAttemptRequest.java`, `AnswerRequest.java`,
  `AttemptResultDto.java`, `AnswerResultDto.java`, `AttemptDto.java`
- Create (test): `attempt\GraderTest.java`, `attempt\AttemptServiceTest.java`,
  `TestData.java`, `CascadeDeletionTest.java`
- Create: `docs\explicatii\notarea.md`

**Interfaces:**
- Consumes: `QuizService.getOwned`, `QuestionRepository`, `UserRepository`,
  `NotificationService`, `TransactionTemplate` (bean-ul pus de Spring Boot), `Clock`.
- Produces:
  - `QuizAttempt`: `id`, `quiz`, `user`, `score`, `totalQuestions`, `startedAt`,
    `finishedAt`;
  - `AttemptAnswer`: `id`, `attempt`, `question`, `chosenOption` (`length = 1`),
    `correct`, `answeredAt`;
  - `QuizAttemptRepository`: `List<QuizAttempt> findByUserIdOrderByFinishedAtDescIdDesc(Long)`
    și `findByUserIdAndQuizIdOrderByFinishedAtDescIdDesc(Long, Long)`;
  - `Grader`: `GradedAttempt grade(List<Question> questions, List<AnswerRequest> answers, LocalDateTime now)`;
  - `record GradedAttempt(int score, int total, List<GradedAnswer> answers)`;
  - `record GradedAnswer(Question question, String chosenOption, boolean correct, LocalDateTime answeredAt)`;
  - `record AnswerRequest(@NotNull Long questionId, String chosenOption, LocalDateTime answeredAt)`;
  - `record SubmitAttemptRequest(LocalDateTime startedAt, @NotNull List<@Valid AnswerRequest> answers)`;
  - `AttemptService`: `AttemptResultDto submit(Long userId, Long quizId, SubmitAttemptRequest)`
    și `List<AttemptDto> list(Long userId, Long quizId)`;
  - `record AttemptResultDto(Long attemptId, int score, int totalQuestions, List<AnswerResultDto> answers)`;
  - `record AnswerResultDto(Long questionId, String text, String chosenOption, String correctOption, boolean correct, String explanation)`;
  - `record AttemptDto(Long id, Long quizId, String quizTitle, int score, int totalQuestions, LocalDateTime startedAt, LocalDateTime finishedAt)`;
  - în teste, `TestData(TestEntityManager em)`, cu `user(String email)`,
    `course(User, String name)`, `document(Course, ProcessingStatus)`,
    `summary(Document, ProcessingStatus)`, `conversation(User, Document)`,
    `message(Conversation)`, `quiz(Document, String title, ProcessingStatus)`,
    `question(Quiz, String correct)`, `attempt(Quiz, User, int score, int total)`,
    `answer(QuizAttempt, Question, boolean correct)` și `notification(User)`. Fiecare
    persistă și întoarce entitatea.
- Constructori: `Grader()`;
  `AttemptService(QuizService, QuestionRepository, QuizAttemptRepository, AttemptAnswerRepository, UserRepository, NotificationService, Grader, TransactionTemplate, Clock)`.

- [ ] **Step 1: Scrie testele care pică**

```java
class GraderTest {
    Grader grader = new Grader();
    LocalDateTime now = LocalDateTime.of(2026, 11, 2, 10, 0);
    // întrebările 1, 2, 3 cu răspunsurile corecte A, B, C

    @Test void countsCorrectAnswers()                       // A, B, D → score 2, total 3, corecte true, true, false
    @Test void lowercaseOptionIsAccepted()                  // "b" la întrebarea 2 → "B", corect
    @Test void missingAnswerIsRejected()                    // 2 răspunsuri la 3 întrebări → 400 "Răspunde la toate întrebările"
    @Test void duplicateAnswerIsRejected()                  // întrebarea 1 de două ori → 400 "Întrebarea 1 are două răspunsuri"
    @Test void answerToAForeignQuestionIsRejected()         // questionId 99 → 400 "Întrebarea 99 nu e în quiz"
    @Test void invalidOptionIsRejected()                    // "E" → 400 "Varianta trebuie să fie A, B, C sau D"
    @Test void missingOrFutureAnsweredAtBecomesNow()        // null și now+5 min → now
}

class AttemptServiceTest {
    // QuizService, QuestionRepository, QuizAttemptRepository, AttemptAnswerRepository, UserRepository,
    // NotificationService mock-uite; new TransactionTemplate(mock(PlatformTransactionManager.class)); ceas fix
    // quiz-ul 7 "Quiz: Curs 3", READY, cu 5 întrebări; save întoarce încercarea cu id 11
    @Test void notReadyQuizGives409()                        // PROCESSING → 409 "Quiz-ul nu e încă gata"
    @Test void submitSavesAttemptAndAnswers()                // 4 corecte din 5 → încercarea salvată cu score 4, totalQuestions 5, finishedAt now; saveAll cu 5 răspunsuri
    @Test void resultRevealsCorrectOptionsAndExplanations()  // fiecare AnswerResultDto are correctOption și explanation (D17)
    @Test void notificationGoesOutAfterSaving()
        // inOrder: attemptRepo.save, apoi notify(5L, ATTEMPT_GRADED, "Quiz: Curs 3, 4 din 5",
        //   Map.of("quizId", 7L, "attemptId", 11L, "score", 4, "total", 5))
    @Test void futureStartedAtBecomesNow()
}

@DataJpaTest
class CascadeDeletionTest {
    @Autowired TestEntityManager em; @Autowired QuizRepository quizzes; @Autowired CourseRepository courses;

    @Test void deletingAQuizRemovesQuestionsAttemptsAndAnswers()
        // quiz cu 2 întrebări, o încercare cu 2 răspunsuri, plus un al doilea quiz;
        // delete, flush, clear → 0 întrebări, încercări și răspunsuri ale primului; al doilea rămâne
    @Test void deletingACourseRemovesEverythingBelowButKeepsNotifications()
        // un curs cu document, rezumat, conversație cu mesaj, quiz, întrebare, încercare și răspuns, plus o notificare;
        // delete, flush, clear → toate numărate 0, notificarea rămâne
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="GraderTest,AttemptServiceTest,CascadeDeletionTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie notarea**

- **`Grader`** e logică pură, fără Spring. Validarea merge în ordinea testelor:
  întrebare străină, dublură, variantă invalidă, apoi lipsă.
- **`AttemptService.submit`:**
  1. verifică quiz-ul: `getOwned`, apoi `READY`;
  2. notează cu `Grader`;
  3. salvează încercarea și răspunsurile în
     `transactionTemplate.execute(...)`;
  4. abia după aceea cheamă `notify` (D40).
- **`startedAt`** lipsă sau din viitor devine `now`.
- **`POST /api/quizzes/{id}/attempts`** (complex 5) răspunde cu 201.

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`. `CascadeDeletionTest` trece pe H2, ceea ce arată că
`@OnDelete` a ajuns în schemă.

- [ ] **Step 5: Tudor scrie `GET /attempts`**

Endpoint-ul 16 din spec §5.2, cu `AttemptService.list`. Fără `quizId` întoarce toate
încercările. Postman: `[CRUD 16]`.

- [ ] **Step 6: Verificarea pe viu**

1. Încercarea la quiz-ul din Task 12, cu 4 răspunsuri bune din 6 → 201, scorul 4,
   corecturile, iar pe WebSocket `ATTEMPT_GRADED` cu „…, 4 din 6”.
2. Un răspuns lipsă → 400.
3. `DELETE /api/quizzes/{id}` (Task 13) pe un quiz cu încercări → 204, iar
   `attempt_answers` nu mai are rândurile lui.

- [ ] **Step 7: Postman și explicația**

Cererea `[complex 5] Trimite încercarea`.

`docs/explicatii/notarea.md`. Pe înțeles: profesorul care corectează cu baremul, pe
care elevul îl vede abia după ce predă lucrarea. Tehnic:

- `Grader` ca logică pură, testată fără Spring;
- de ce tranzacția, iar notificarea după ea;
- cum face MySQL ștergerea în cascadă (D39).

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 8: Commit-uri**

Al lui Claude: `Server: notarea incercarilor si stergerea in cascada`, cu
`Co-Authored-By`. Al lui Tudor, separat, pentru `GET /attempts`. Apoi `git push`.

---

### Task 15: Progresul (tiparul 5, query-uri custom)

**Cine scrie:**
- **`GET /progress/courses`:** Claude, ca exemplu explicat.
- **`GET /progress/weak-questions`:** Tudor, după testul scris de Claude.

**Files:**
- Create: `progress\ProgressRepository.java`, `ProgressService.java`,
  `ProgressController.java`, `CourseProgressDto.java`, `WeakQuestionDto.java`
- Create (test): `progress\ProgressRepositoryTest.java`, `progress\ProgressServiceTest.java`
- Create: `docs\explicatii\query-urile-custom.md`

**Interfaces:**
- Consumes: entitățile din task-urile 3, 6, 12 și 14; `TestData`.
- Produces:
  - `ProgressRepository extends Repository<QuizAttempt, Long>`, cu:
    - `@Query List<CourseProgressDto> courseProgress(@Param("userId") Long userId)`;
    - `@Query List<WeakQuestionDto> weakQuestions(@Param("userId") Long userId, Pageable page)`;
  - `record CourseProgressDto(Long courseId, String courseName, Long attemptCount, Double averagePercent)`;
  - `record WeakQuestionDto(Long questionId, String questionText, Long quizId, String quizTitle, Long timesAnswered, Long timesWrong)`;
  - `ProgressService`: `List<CourseProgressDto> courses(Long userId)`, care rotunjește
    media la o zecimală, și `List<WeakQuestionDto> weakQuestions(Long userId, int limit)`.
    O limită în afara intervalului 1–50 dă 400, cu
    `limit trebuie să fie între 1 și 50`.
- Constructori: `ProgressService(ProgressRepository)`.

**Query-ul pentru `courseProgress`,** scris de Claude:

```sql
select new aistudyhub.server.progress.CourseProgressDto(
    c.id, c.name, count(a.id), avg(a.score * 100.0 / a.totalQuestions))
from Course c
    left join Document d on d.course = c
    left join Quiz q on q.document = d
    left join QuizAttempt a on a.quiz = q and a.user.id = :userId
where c.user.id = :userId
group by c.id, c.name
order by c.name
```

**Query-ul pentru `weakQuestions`** e al lui Tudor. Pornește de la `AttemptAnswer`,
are JOIN pe întrebare, quiz și încercare, filtrează pe utilizator, face GROUP BY pe
întrebare și HAVING pe greșeli, iar ordinea e după greșeli, descrescător.

- [ ] **Step 1: Scrie testele care pică**

```java
@DataJpaTest
class ProgressRepositoryTest {
    // Ana: "Baze de date", fără încercări; "SCD" → un quiz cu q1, q2, q3 și două încercări:
    //   1/3 (q1 greșit, q2 greșit, q3 corect) și 2/3 (q1 greșit, q2 corect, q3 corect).
    //   Deci q1 e greșită de 2 ori, q2 o dată, q3 niciodată.
    // Bob: un curs propriu, cu o încercare 0/2.
    @Test void courseProgressIncludesCoursesWithoutAttempts()
        // → "Baze de date": 0 încercări, media null; "SCD": 2 încercări, media isCloseTo(50.0, within(0.01));
        //   în ordinea numelui
    @Test void courseProgressIgnoresOtherUsers()                 // cursul lui Bob nu apare la Ana
    @Test void weakQuestionsAreOrderedByMistakes()               // → q1 (răspunsă 2, greșită 2), apoi q2 (2, 1); q3 (2, 0) lipsește
    @Test void weakQuestionsRespectTheLimit()                    // PageRequest.of(0, 1) → doar q1
}

class ProgressServiceTest {
    @Test void averageIsRoundedToOneDecimal()   // 66.6666 din repository → 66.7
    @Test void limitOutsideOneToFiftyGives400() // 0 și 51 → 400
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest="ProgressRepositoryTest,ProgressServiceTest"`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Claude scrie `courseProgress`, service-ul și `GET /api/progress/courses`**

Complex 6. Testele pentru `weakQuestions` rămân roșii.

- [ ] **Step 4: Tudor scrie `weakQuestions` și `GET /api/progress/weak-questions?limit=`**

Complex 7, cu `limit` implicit 10.

- [ ] **Step 5: Rulează testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Verificarea pe viu, Postman și explicația**

Cererile `[complex 6, custom] Progres pe curs` și
`[complex 7, custom] Întrebări slabe`. Pe datele din task-urile 12 și 14, „SCD” are o
încercare și media ei.

`docs/explicatii/query-urile-custom.md`. Pe înțeles: catalogul care face media pe
fiecare materie. Tehnic:

- JPQL față de SQL;
- de ce LEFT JOIN;
- ce face GROUP BY și ce face HAVING;
- de ce JPQL, ca să meargă și pe H2 (D37);
- unde se vede în Postman că sînt custom.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 7: Commit-uri**

Al lui Claude, pentru pașii 1–3: `Server: progresul pe curs, primul query custom`, cu
`Co-Authored-By`. Al lui Tudor, pentru pasul 4. Apoi `git push`.

---

### Task 16: Recuperarea la pornire (D25)

**Cine scrie:** Claude.

**Files:**
- Modify: `DocumentRepository`, `SummaryRepository`, `QuizRepository`
- Create: `config\StartupRecovery.java`
- Create (test): `config\StartupRecoveryTest.java`

**Interfaces:**
- Produces:
  - `DocumentRepository`: `@Modifying @Query int failProcessing(@Param("message") String message)`,
    care trece pe `FAILED` documentele `PROCESSING` și le pune `errorMessage`;
  - `SummaryRepository` și `QuizRepository`: `@Modifying @Query int failProcessing()`;
  - `StartupRecovery implements ApplicationRunner`, cu `run` `@Transactional`, care
    scrie în log câte rânduri a schimbat.
- Constructori: `StartupRecovery(DocumentRepository, SummaryRepository, QuizRepository)`.

- [ ] **Step 1: Scrie testul care pică**

```java
@DataJpaTest
@Import(StartupRecovery.class)
class StartupRecoveryTest {
    @Test void processingRowsBecomeFailed()
        // un document PROCESSING și unul READY, un rezumat PROCESSING, un quiz PROCESSING → run(null), flush, clear →
        // primul document FAILED, cu "Serverul s-a oprit în timpul procesării"; al doilea rămâne READY;
        // rezumatul și quiz-ul sînt FAILED
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./mvnw -q test -Dtest=StartupRecoveryTest`
Expected: `COMPILATION ERROR`.

- [ ] **Step 3: Scrie query-urile și `StartupRecovery`**

- [ ] **Step 4: Rulează testele și vezi că trec**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Verificarea pe viu**

1. Pornește un upload.
2. Oprește serverul în prima secundă, cu `taskkill`.
3. Pornește serverul din nou.

Expected: log-ul spune „1 documente trecute pe FAILED”, sau 0 dacă procesarea a
apucat să se termine. Documentul nu rămâne `PROCESSING`.

- [ ] **Step 6: Commit**

```bash
git add server/src
git commit -m "Server: la pornire, ce a ramas in procesare trece pe FAILED

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 17: Verificarea fazei 1, de la cap la coadă

**Cine face:** Claude verifică și scrie. Tudor rulează colecția și explică înapoi.

**Files:**
- Modify: `docs\postman\ai-study-hub.postman_collection.json`, `docs\jurnal.md`
- Create: `docs\design\2026-10-20-ai-study-hub-faza-1.md`, adică o copie a planului
  (D30)
- Modify, în AIS-OS: `Facultate\ai-study-hub\CLAUDE.md`, `Facultate\memory\stare.md`

- [ ] **Step 1: Toate testele**

Run: `./mvnw -q test`
Expected: `BUILD SUCCESS`, cu toate clasele de test din plan.

- [ ] **Step 2: Colecția are cele 28 de cereri**

Run: `grep -o '"name": "\[[^"]*' docs/postman/ai-study-hub.postman_collection.json | sort`
Expected: 3 `[cont]`, `[CRUD 1]`–`[CRUD 18]` și `[complex 1]`–`[complex 7]`, dintre
care 6 și 7 marcate `custom`.

- [ ] **Step 3: Tudor rulează colecția de la cap la coadă**

În Postman: login, apoi fiecare folder pe rând, cu PDF-urile din `docs\pdf-test\`.
Separat, **New → WebSocket**, la `ws://localhost:8083/ws?token={{token}}`, lăsat
deschis cât timp rulează folderul „Complexe”.
Expected: fiecare cerere are codul din spec §5. WebSocket-ul primește
`DOCUMENT_READY`, `SUMMARY_READY`, `CHAT_REPLY`, `QUIZ_READY` și `ATTEMPT_GRADED`.
Cu `eroare-ai.pdf` vin și `SUMMARY_FAILED`, `CHAT_FAILED` și `QUIZ_FAILED`.

- [ ] **Step 4: Al doilea cont**

Cu token-ul lui Bob: `GET`, `PUT` și `DELETE` pe id-urile Anei, la cursuri,
documente, conversații, quiz-uri și notificări.
Expected: 404 peste tot.

- [ ] **Step 5: Consistența (spec §4.4)**

Tot ce s-a citit la pasul 3 a fost creat din API, nimic din Workbench.
`SELECT COUNT(*) FROM documents WHERE status = 'PROCESSING'` dă 0.

- [ ] **Step 6: Tudor explică înapoi**

Trei endpoint-uri alese la întâmplare de Claude, unul din fiecare categorie: CRUD,
complex și custom. Tudor răspunde cu cele patru întrebări. Apoi exercițiul de
modificare live din spec §11: un câmp nou la `Course`, de la entitate până în
răspunsul din Postman. Se face pe o ramură separată, care se șterge după.

- [ ] **Step 7: Jurnalul**

`docs/jurnal.md`, secțiunea `## Faza 1 · Serverul · <data>`, cu cele patru paragrafe:

- **Ce s-a construit;**
- **Cine a scris ce:** pe task-uri, după commit-uri;
- **De studiat:** fișierele din `docs\explicatii\` și clasele-exemplu;
- **Întrebări deschise:** ce a rămas de la pasul 6.

- [ ] **Step 8: Commit și push**

```bash
git add docs
git commit -m "Faza 1: verificarea, colectia Postman completa si jurnalul

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

- [ ] **Step 9: AIS-OS**

- **`Facultate\ai-study-hub\CLAUDE.md`:** stadiul, adică faza 1 gata.
- **`Facultate\memory\stare.md`:** faza 1 gata; pasul următor e planul fazei 2, web-ul.

Commit în AIS-OS, doar pe aceste fișiere.

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
