# ai-study-hub, faza 3: Android — plan de implementare

> **Pentru agenți:** SUB-SKILL OBLIGATORIU: superpowers:subagent-driven-development
> (recomandat) sau superpowers:executing-plans, ca planul să fie executat task cu
> task. Pașii folosesc căsuțe (`- [ ]`) pentru urmărire.

**Ținta:** pe telefonul real merg cele 3 operații din spec §8.2: cursurile și
documentele filtrate, cu rezumatul (view filtrat); quiz-ul cu o întrebare pe ecran
(send data); notificările live cu vibrație (notifications). Telefonul se conectează
la laptop prin hotspot.

**Arhitectura:** o aplicație Android în Java, cu ecrane XML, în `android\`.

- **Ecranele** sînt câte un `Activity`.
- **Cererile REST** trec prin Retrofit, cu `enqueue`, deci pe alt fir decât ecranul.
- **Răspunsurile** ajung înapoi printr-o singură clasă, `ApiCallback`, care tratează
  erorile și 401.
- **WebSocket-ul** e un `LiveSocket` cu OkHttp, ținut în clasa `App`, ca să rămână
  deschis cât treci de la un ecran la altul.
- **Logica fără ecran,** adică adresa serverului, quiz-ul și reconectarea, stă în
  clase Java simple, testate cu JUnit.

**Stack:** Android Studio, ultima versiune stabilă. AGP, Gradle și SDK-ul sînt cele
puse de wizard; la 20 octombrie, ultimele stabile sînt AGP 9.4.1 și Gradle 9.8.2.
Java 17 ca nivel de limbaj, `minSdk` 26. Retrofit 3.0.0 și converter-gson 3.0.0, cu
OkHttp 4.12.0 adus de Retrofit. JUnit 4 pentru testele locale.

**Spec:** `docs\superpowers\specs\2026-10-03-ai-study-hub-design.md`. Planul acoperă
faza 3 din spec §10 și pornește după planul fazei 2.

## Constrângeri globale

- **Folderul:** `SCD-Proiect\android\`. Comenzile Gradle pornesc de aici, din Git
  Bash: `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`. Serverul rulează în
  paralel, din `server\`.
- **Pachetul** e `aistudyhub.android` (D54), cu subpachetele `data`, `net`,
  `net.dto`, `live`, `quiz`, `ui` și `util`.
- **Codul aplicației e doar Java** (D14). Fișierele de build rămân în Kotlin DSL,
  cum le face Android Studio (D54). Ele sînt configurație, nu cod de-al nostru.
- **Dependențe noi,** doar trei: `com.squareup.retrofit2:retrofit:3.0.0` și
  `com.squareup.retrofit2:converter-gson:3.0.0`, trecute în `gradle/libs.versions.toml`,
  plus `junit:junit:4.13.2` la teste, dacă wizard-ul nu l-a pus deja. OkHttp nu se
  adaugă separat.
- **Regula firului principal (spec §8.1):**
  - nicio cerere de rețea pe firul ecranului: Retrofit doar cu `enqueue`, niciodată
    `execute`;
  - `LiveSocket` primește mesajele pe firul OkHttp și le dă ecranelor doar prin
    `new Handler(Looper.getMainLooper()).post(...)`.
- **Listele** sînt `ListView` cu `ArrayAdapter` (D55). Un element se afișează cu
  `android.R.layout.simple_list_item_2`, prin `getView` suprascris.
- **DTO-urile** sînt clase cu câmpuri publice, citite de Gson. Datele calendaristice
  sînt `String` (D57) și se afișează prin `Dates.format`.
- **Textele** stau în `res/values/strings.xml`, în română, cu diacritice, exact cum
  le dă planul. Nimic scris direct în layout sau în cod, în afară de mesajele
  venite de la server.
- **Erorile:** `ApiCallback` arată mesajul serverului într-un `Toast`, sau
  „Serverul nu răspunde.” la eșec de rețea. La 401 golește sesiunea, închide
  `LiveSocket` și deschide `LoginActivity` peste tot, cu
  `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK` (D61).
- **Timpii OkHttp:** 10 secunde la conectare și 30 la citire.
- **Metoda mixtă (spec §11):**
  - **Claude (exemplu explicat)** scrie codul și o explicație în `docs\explicatii\android.md`;
  - **Tudor (repetiție)** scrie ecranul de cursuri, după `NotificationsActivity`.
    Claude revizuiește fără să rescrie.
- **Verificarea pe telefon** o face Tudor, după `docs\verificare-android.md`, și îi
  trimite lui Claude ce a văzut.
  - Până la Task 7, telefonul e legat prin USB, cu `adb reverse tcp:8083 tcp:8083`,
    iar adresa serverului din aplicație e `localhost:8083`.
  - `adb` stă în `%LOCALAPPDATA%\Android\Sdk\platform-tools\`.
- **Commit-urile:** ca în fazele 1 și 2, apoi `git push`.
- **Descărcări:** Android Studio, cam 1,3 GB, apoi SDK-ul, cam 3–4 GB, cu
  dependențele Gradle. Se fac doar după ce Tudor spune da.

## Completări la spec, făcute la scrierea planului

Intră în spec ca D54–D61, în același commit cu planul:

- **D54.** Proiectul se creează cu wizard-ul Android Studio:
  - șablonul „Empty Views Activity”, limbajul Java, `minSdk` 26 și pachetul
    `aistudyhub.android`;
  - fișierele de build rămân în Kotlin DSL, cum le pune wizard-ul, iar codul
    aplicației e doar Java;
  - AGP, Gradle și SDK-ul sînt cele ale wizard-ului; Retrofit și converter-gson sînt
    fixate la 3.0.0.
- **D55.** Listele sînt `ListView` cu `ArrayAdapter`, nu `RecyclerView`. Sînt mai
  puține clase de explicat pentru liste de câteva zeci de rânduri.
- **D56.** `LiveSocket` stă în clasa `App`. Se deschide după login și la pornire,
  dacă există token, și se închide la logout. Se reconectează ca pe web: la 3
  secunde, cu oprire după 5 eșecuri la rând (D50).
- **D57.** Datele calendaristice din DTO-urile Android sînt `String`, fiindcă Gson nu
  citește singur `LocalDateTime`. Se formatează în `Dates`.
- **D58.** Logica quiz-ului stă în `QuizSession`, testată cu JUnit. `QuizActivity` nu
  se recreează la rotire (`android:configChanges`), ca răspunsurile să nu se piardă.
- **D59.** Adresa serverului se normalizează în `ServerAddress`: portul 8083 e
  implicit, iar `http://`, `/api` și `/` de la final se acceptă. Clasa e testată cu
  JUnit.
- **D60.** Telefonul arată notificare de sistem doar pentru evenimentele salvate,
  adică cele cu `notificationId`. `CHAT_REPLY` nu, fiindcă pe telefon nu există chat.
- **D61.** Răspunsurile Retrofit trec printr-o singură clasă, `ApiCallback`. Un 401
  golește sesiunea și duce la login.

## Unde trebuie să fie atent review-ul

Cinci situații care pot apărea repede, cu comportamentul așteptat:

1. **Serverul nu se vede:** adresă greșită, firewall sau hotspot oprit. Login-ul arată
   „Serverul nu răspunde.” în cel mult 10 secunde, fără să se blocheze ecranul. Task
   2, A2.4, și Task 7, A7.2.
2. **Telefonul e rotit în mijlocul quiz-ului.** Întrebarea curentă și răspunsurile
   rămân. Task 6, A6.4.
3. **Permisiunea de notificări e refuzată.** Aplicația merge mai departe, lista
   „Notificări” se încarcă, iar un `Toast` explică o singură dată că notificările
   sînt oprite. Task 3, A3.5.
4. **Token-ul e șters sau a expirat.** Prima cerere duce la login, iar WebSocket-ul se
   oprește după 5 încercări. Task 4, A4.4, plus `ReconnectPolicyTest` din Task 3.
5. **Adresa e scrisă cu `http://`, cu `/` la final sau fără port.** Merge la fel.
   Testul: `ServerAddressTest`, din Task 2.

---

## Structura fișierelor

```
android\                                   generat de wizard (Task 1), apoi:
├── gradle\libs.versions.toml              + retrofit, converter-gson
├── app\build.gradle.kts                   + dependențele
└── app\src\
    ├── main\AndroidManifest.xml           permisiunile, App, ecranele
    ├── main\res\layout\                   activity_login, activity_courses, activity_documents,
    │                                      activity_document, activity_quiz, activity_notifications
    ├── main\res\menu\courses_menu.xml     „Notificări”, „Ieșire”
    ├── main\res\values\strings.xml        toate textele
    ├── main\java\aistudyhub\android\
    │   ├── App.java                       Session, ApiClient, LiveSocket; canalul de notificări
    │   ├── data\Session.java              adresa, token-ul, numele, în SharedPreferences
    │   ├── net\ServerAddress.java         normalizarea adresei
    │   ├── net\ApiService.java            interfața Retrofit
    │   ├── net\ApiClient.java             Retrofit cu token-ul pus pe fiecare cerere
    │   ├── net\ApiCallback.java           erorile, 401, „Serverul nu răspunde.”
    │   ├── net\dto\                       LoginRequest, LoginResponse, Course, DocumentItem, Summary,
    │   │                                  QuizItem, QuizDetail, Question, SubmitAttemptRequest,
    │   │                                  AnswerRequest, AttemptResult, AnswerResult,
    │   │                                  NotificationItem, ErrorBody, SocketEvent
    │   ├── live\LiveSocket.java           WebSocket-ul, cu ascultători pe firul ecranului
    │   ├── live\ReconnectPolicy.java      3 secunde, maximum 5 eșecuri la rând
    │   ├── live\NotificationHelper.java   canalul și notificarea cu vibrație
    │   ├── quiz\QuizSession.java          răspunsurile, ordinea, cererea finală
    │   ├── util\Dates.java                formatarea datelor
    │   └── ui\LoginActivity, CoursesActivity, DocumentsActivity, DocumentActivity,
    │          QuizActivity, NotificationsActivity
    └── test\java\aistudyhub\android\      ServerAddressTest, ReconnectPolicyTest, QuizSessionTest
docs\
├── verificare-android.md                  lista de verificare, completată task cu task
├── ghid-instalare.md                      secțiunea Android (Task 7)
└── explicatii\android.md
```

---

### Task 1: Android Studio, proiectul și telefonul

**Cine face:** Tudor, după pașii de mai jos. Claude verifică fișierele și build-ul.

**Files:** tot ce generează wizard-ul în `android\`, plus `docs\verificare-android.md`.

- [ ] **Step 1: Claude cere acordul pentru descărcări**

Android Studio are cam 1,3 GB, iar SDK-ul cu dependențele cam 3–4 GB. Claude
așteaptă „da”.

- [ ] **Step 2: Tudor verifică telefonul**

**Setări → Despre telefon → Versiune Android.** Tudor trimite versiunea.
Expected: 8.0 sau mai nouă. Dacă e mai veche, Claude se oprește și discută `minSdk`
cu Tudor (spec §17).

- [ ] **Step 3: Tudor instalează Android Studio**

1. Descarci Android Studio de pe `https://developer.android.com/studio` și îl
   instalezi cu opțiunile implicite.
2. La prima pornire alegi **Standard** și aștepți să se termine descărcarea SDK-ului.

- [ ] **Step 4: Tudor creează proiectul**

1. **New Project → Empty Views Activity → Next.**
2. Name: `AI Study Hub`. Package name: `aistudyhub.android`.
3. Save location:
   `C:\Users\40747\OneDrive\Documents\Facultate\An 4\Semestrul 1\SCD-Proiect\android`.
4. Language: **Java**. Minimum SDK: **API 26**. Build configuration language: lași
   ce e implicit. Apoi **Finish**.
5. Aștepți să se termine Gradle Sync, jos.

- [ ] **Step 5: Claude verifică ce a ieșit**

Run: `ls android/app/src/main/java/aistudyhub/android/ && grep -E "minSdk|compileSdk|targetSdk|namespace" android/app/build.gradle.kts`
Expected: `MainActivity.java`, `minSdk = 26` și `namespace = "aistudyhub.android"`.
`compileSdk` și `targetSdk` se notează pentru jurnal.

Run: `cd android && ./gradlew assembleDebug`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Tudor pornește aplicația pe telefon**

1. Pe telefon: **Despre telefon**, apeși de 7 ori pe **Build number**, apoi
   **Opțiuni dezvoltator → Depanare USB**, pe pornit.
2. Legi telefonul prin USB și accepți pe ecran „Permiți depanarea USB?”.
3. În Android Studio alegi telefonul sus și apeși **Run ▶**.

Expected: pe telefon apare aplicația „AI Study Hub” cu „Hello World!”.

- [ ] **Step 7: Scrie `docs\verificare-android.md`**

Formatul rândurilor e cel de la web: `- [ ] A<task>.<n> — <ce faci> → <ce vezi>`. Se
trec A1.1, versiunea Android a telefonului, și A1.2, „Hello World!” pe telefon, ca
făcute.

- [ ] **Step 8: Commit**

Commit-ul e al lui Tudor, fiindcă el a generat proiectul:
`Android: proiectul generat de Android Studio`, cu `android/` și
`docs/verificare-android.md`. Apoi `git push`. Înainte, `git status` trebuie să nu
arate `android/local.properties` și nici `build/`.

---

### Task 2: Rețeaua, sesiunea și login-ul

**Cine scrie:** Claude, ca exemplu explicat: Retrofit, firul principal și ecranele.

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `AndroidManifest.xml`,
  `res/values/strings.xml`
- Delete: `MainActivity.java`, `activity_main.xml`
- Create: `App.java`, `data/Session.java`, `net/ServerAddress.java`,
  `net/ApiService.java`, `net/ApiClient.java`, `net/ApiCallback.java`, toate fișierele
  din `net/dto/`, `util/Dates.java`
- Create: `ui/LoginActivity.java`, `activity_login.xml`, `ui/CoursesActivity.java`
  (deocamdată doar meniul), `activity_courses.xml`, `res/menu/courses_menu.xml`
- Create (test): `ServerAddressTest.java`
- Create: `docs/explicatii/android.md`

**Interfaces:**
- Produces:
  - **`ServerAddress`:**
    - `static ServerAddress parse(String input)`, care aruncă
      `IllegalArgumentException("Adresa serverului nu e validă")`;
    - `String apiBaseUrl()`, de forma `http://h:p/api/`, cu `/` la final, cum cere
      Retrofit;
    - `String webSocketUrl()`, de forma `ws://h:p/ws`;
    - `String display()`, de forma `h:p`.
  - **`Session(Context)`:** `getServerAddress()`, implicit `"192.168.137.1:8083"`;
    `getToken()`, `getDisplayName()`, `save(String server, String token, String name)`,
    `clearToken()`, care păstrează adresa serverului, și `hasToken()`. Fișierul de
    preferințe e `aistudyhub`.
  - **`ApiClient`:** `static ApiService create(Session)`. Folosește un `OkHttpClient`
    cu un interceptor care pune `Authorization: Bearer <token>` când există token, și
    timpii din constrângeri. Baza e `ServerAddress.parse(session.getServerAddress()).apiBaseUrl()`.
  - **`ApiService`,** metodele Retrofit, toate cu `Call<...>`:

    | Metoda | Cererea |
    |---|---|
    | `login(LoginRequest)` | `POST auth/login` |
    | `logout()` | `POST auth/logout` |
    | `getCourses()` | `GET courses` |
    | `getDocuments(@Query("courseId") Long, @Query("status") String)` | `GET documents` |
    | `getSummaries(@Path("id") long)` | `GET documents/{id}/summaries` |
    | `getQuizzes(@Query("documentId") Long)` | `GET quizzes` |
    | `getQuiz(@Path("id") long)` | `GET quizzes/{id}` |
    | `submitAttempt(@Path("id") long, SubmitAttemptRequest)` | `POST quizzes/{id}/attempts` |
    | `getNotifications(@Query("unread") Boolean)` | `GET notifications` |
    | `markRead(@Path("id") long)` | `PUT notifications/{id}/read` |

  - **`ApiCallback<T> implements Callback<T>`:**
    - abstractă, cu `onSuccess(T body)`;
    - constructorul primește `Activity`;
    - tratează 401, mesajul din `ErrorBody` și eșecul de rețea, după constrângeri;
    - are metoda suprascriibilă `onDone()`, chemată mereu la final, de exemplu ca să
      reactiveze un buton.
  - **`App extends Application`:** `static App get(Context)`, plus `session()`,
    `api()` și `resetApi()`. `resetApi()` se cheamă după ce se schimbă adresa.
  - **DTO-urile,** cu câmpurile din spec §5.2–§5.4 și numele JSON identice:
    - `LoginRequest(email, password)`, `LoginResponse(token, displayName, expiresAt)`;
    - `Course(id, name, description, createdAt)`;
    - `DocumentItem(id, courseId, courseName, title, status, pageCount, errorMessage, uploadedAt)`;
    - `Summary(id, content, modelName, status, createdAt)`;
    - `QuizItem(id, documentId, documentTitle, title, status, questionCount, createdAt)`;
    - `QuizDetail(id, title, status, questions)` și
      `Question(id, text, optionA, optionB, optionC, optionD)`;
    - `SubmitAttemptRequest(startedAt, answers)` și
      `AnswerRequest(questionId, chosenOption, answeredAt)`;
    - `AttemptResult(attemptId, score, totalQuestions, answers)` și
      `AnswerResult(questionId, text, chosenOption, correctOption, correct, explanation)`;
    - `NotificationItem(id, type, message, read, createdAt)`;
    - `ErrorBody(status, message)`;
    - `SocketEvent(type, notificationId, message, data)`, cu `data` de tipul
      `Map<String, Object>`;
  - **`Dates.format(String iso)`** întoarce `dd.MM.yyyy, HH:mm`, sau textul primit
    dacă nu se poate citi.
  - **`courses_menu.xml`:** `action_notifications`, cu „Notificări”, și
    `action_logout`, cu „Ieșire”.

- [ ] **Step 1: Scrie testul care pică**

```java
public class ServerAddressTest {
    @Test public void hostAndPort() {
        ServerAddress a = ServerAddress.parse("192.168.137.1:8083");
        assertEquals("http://192.168.137.1:8083/api/", a.apiBaseUrl());
        assertEquals("ws://192.168.137.1:8083/ws", a.webSocketUrl());
    }
    @Test public void missingPortBecomes8083()      // "192.168.137.1" → "http://192.168.137.1:8083/api/"
    @Test public void schemeAndTrailingSlashAreAccepted() // "http://192.168.1.10:8083/" → "http://192.168.1.10:8083/api/"
    @Test public void apiSuffixIsRemoved()          // "http://localhost:8083/api" → "http://localhost:8083/api/", ws "ws://localhost:8083/ws"
    @Test public void spacesAreTrimmed()            // " 10.0.0.5:8083 " → display() "10.0.0.5:8083"
    @Test public void invalidInputIsRejected()      // "", "abc def", "192.168.1.1:port" → IllegalArgumentException "Adresa serverului nu e validă"
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./gradlew testDebugUnitTest --tests "aistudyhub.android.net.ServerAddressTest"`
Expected: eroare de compilare, cu `cannot find symbol: class ServerAddress`.

- [ ] **Step 3: Scrie `ServerAddress`**

Folosește `java.net.URI` după ce pune `http://` în față când lipsește. Gazda trebuie
să existe; portul lipsă (`-1`) devine 8083; calea `/api` sau `/` se ignoră.

- [ ] **Step 4: Rulează și vezi că trece**

Run: `./gradlew testDebugUnitTest --tests "aistudyhub.android.net.ServerAddressTest"`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Scrie restul fișierelor**

- **`AndroidManifest.xml`:**
  - permisiunile `INTERNET`, `VIBRATE` și `POST_NOTIFICATIONS`;
  - `<application android:name=".App" android:usesCleartextTraffic="true" ...>`;
  - `LoginActivity` e ecranul de pornire.
- **`LoginActivity`:**
  - câmpurile „Adresa serverului”, completată din `Session`, „Email” și „Parolă”,
    plus butonul „Intră”;
  - o adresă invalidă arată „Adresa serverului nu e validă” sub câmp, fără cerere;
  - la apăsare, butonul se dezactivează până la `onDone()`;
  - după login: `session.save`, apoi `CoursesActivity`, iar ecranul de login se
    închide;
  - dacă la pornire `session.hasToken()`, sare direct la `CoursesActivity`.
- **`CoursesActivity`:**
  - deocamdată arată „Bine ai venit, <nume>”, plus meniul;
  - „Ieșire” cheamă `logout()`, ignoră erorile, apoi `clearToken()` și duce la
    login.

- [ ] **Step 6: Build-ul**

Run: `./gradlew assembleDebug testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Adaugă verificările A2.x și le face Tudor**

Telefonul e legat prin USB, iar Claude rulează `adb reverse tcp:8083 tcp:8083`.

- A2.1 — adresa `localhost:8083`, contul tău → „Bine ai venit, <nume>”.
- A2.2 — parola greșită → `Toast` „Email sau parolă greșită”, rămâi pe login.
- A2.3 — închizi aplicația din lista de recente și o redeschizi → intri direct, fără
  login.
- A2.4 — adresa `10.1.2.3:8083` → în cel mult 10 secunde, „Serverul nu răspunde.”.
  Ecranul nu se blochează între timp.
- A2.5 — „Ieșire” → ecranul de login, cu adresa păstrată.

- [ ] **Step 8: Explicația**

`docs/explicatii/android.md`. Pe înțeles:

- un `Activity` e o cameră, iar un `Intent` e ușa spre altă cameră;
- firul principal e casierul care nu are voie să plece de la casă. Dacă pleacă după
  marfă, adică după o cerere de rețea, coada îngheață, iar Android închide aplicația.
  E aceeași idee ca la `ServerMultifir` și ca la `@Async`, a treia oară în proiect;
- Retrofit e curierul care pleacă în locul casierului și revine cu pachetul.

Tehnic:

- `enqueue` față de `execute`;
- interceptorul cu token-ul;
- `ApiCallback` și 401;
- `SharedPreferences`.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 9: Commit**

`Android: retea cu Retrofit, sesiunea si login-ul`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 3: Notificările live (operația 3)

**Cine scrie:** Claude. WebSocket-ul pe telefon e o parte unică, iar
`NotificationsActivity` e primul ecran cu listă, modelul pentru Task 4.

**Files:**
- Create: `live/ReconnectPolicy.java`, `live/LiveSocket.java`,
  `live/NotificationHelper.java`, `ui/NotificationsActivity.java`,
  `activity_notifications.xml`
- Modify: `App.java`, cu `liveSocket()` și canalul creat în `onCreate`;
  `LoginActivity` și `CoursesActivity`, pentru conectare, permisiune și meniu;
  `AndroidManifest.xml`
- Create (test): `ReconnectPolicyTest.java`

**Interfaces:**
- Consumes: `Session`, `ServerAddress.webSocketUrl()`, `SocketEvent`, `ApiCallback`.
- Produces:
  - **`ReconnectPolicy`,** cu constantele `DELAY_MS = 3000` și `MAX_FAILURES = 5`.
    Metodele: `void onOpen()`, care resetează contorul; `void onFailure()`;
    `boolean shouldRetry()`; `void stop()`, după care `shouldRetry()` e `false`
    pentru totdeauna.
  - **`LiveSocket`:**
    - `void connect()`, cu URL-ul și token-ul din `Session`;
    - `void disconnect()`, care cheamă `policy.stop()`;
    - `void addListener(Consumer<SocketEvent>)` și `void removeListener(Consumer<SocketEvent>)`.
      Ascultătorii sînt chemați pe firul ecranului.
    - La fiecare `SocketEvent` cu `notificationId != null` cheamă
      `NotificationHelper.show(context, event.message)` (D60).
  - **`NotificationHelper`:**
    - `static void createChannel(Context)`: id-ul `aistudyhub_live`, numele
      „Notificări AI Study Hub”, `IMPORTANCE_HIGH`, cu vibrația
      `{0, 250, 150, 250}`;
    - `static void show(Context, String message)`: titlul „AI Study Hub”, textul
      mesajului. Atingerea ei deschide `NotificationsActivity`, prin
      `PendingIntent.FLAG_IMMUTABLE`. Dacă permisiunea lipsește, nu face nimic.

- [ ] **Step 1: Scrie testul care pică**

```java
public class ReconnectPolicyTest {
    @Test public void retriesUntilFiveFailuresInARow()   // 4 × onFailure → shouldRetry true; al 5-lea → false
    @Test public void openResetsTheCounter()             // 4 × onFailure, onOpen, 4 × onFailure → shouldRetry true
    @Test public void stopIsFinal()                      // stop(), apoi onOpen → shouldRetry false
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./gradlew testDebugUnitTest --tests "aistudyhub.android.live.ReconnectPolicyTest"`
Expected: eroare de compilare.

- [ ] **Step 3: Scrie `ReconnectPolicy`, `LiveSocket` și `NotificationHelper`**

- **`LiveSocket`:**
  - în `onOpen`: `policy.onOpen()`;
  - în `onFailure` și `onClosed`: `policy.onFailure()`. Dacă `shouldRetry()`,
    programează `connect()` după `DELAY_MS`, pe un `Handler` de pe firul principal;
  - mesajele se citesc cu Gson în `SocketEvent`.
- **Unde se deschide conexiunea:** `App.onCreate`, dacă există token, și
  `LoginActivity`, după login.
- **Unde se închide:** la „Ieșire” și la orice 401, prin `ApiCallback`.

- [ ] **Step 4: Rulează testul și vezi că trece**

Run: `./gradlew testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Scrie `NotificationsActivity` și meniul**

- **`NotificationsActivity`:**
  - titlul e „Notificări”, cu o listă a notificărilor necitite, cerute la deschidere
    (`getNotifications(true)`);
  - fiecare element arată mesajul pe primul rând și data pe al doilea;
  - atingerea unui element → `markRead`, apoi elementul dispare din listă;
  - lista goală arată „Nicio notificare necitită.”;
  - ascultă `LiveSocket` și reîncarcă lista la orice eveniment cu `notificationId`.
    Se abonează în `onStart` și se dezabonează în `onStop`.
- **Meniul din `CoursesActivity`:**
  - „Notificări” deschide ecranul;
  - în `onResume`, titlul devine „Notificări (<n>)”, cu `n` din
    `getNotifications(true)`. Asta e cererea de la redeschidere din spec §8.2.
- **Permisiunea:** pe Android 13+, la prima deschidere a `CoursesActivity`, se cere
  `POST_NOTIFICATIONS`. Dacă e refuzată, apare o singură dată `Toast`-ul
  „Notificările sînt oprite din setări. Le vezi în «Notificări».”.

- [ ] **Step 6: Build-ul**

Run: `./gradlew assembleDebug testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Adaugă verificările A3.x și le face Tudor**

- A3.1 — prima pornire după login → telefonul cere permisiunea de notificări; o
  accepți.
- A3.2 — cu aplicația deschisă, urci un PDF de pe web → telefonul vibrează și arată
  „Documentul „…” e gata.”.
- A3.3 — apeși **Home**, apoi generezi un quiz pe web → notificarea vine și cu
  aplicația în fundal. O atingi și se deschide „Notificări”.
- A3.4 — închizi aplicația din recente, generezi un rezumat pe web, apoi
  redeschizi → nicio vibrație cât a fost închisă (limita din spec §8.2), dar meniul
  arată „Notificări (n)”, iar lista conține rezumatul.
- A3.5 — reinstalezi aplicația, refuzi permisiunea → apare `Toast`-ul o singură dată,
  iar lista „Notificări” merge.
- A3.6 — atingi o notificare din listă → dispare, iar contorul din meniu scade la
  întoarcere.

- [ ] **Step 8: Explicația**

Se adaugă în `docs/explicatii/android.md`:

- de ce `LiveSocket` stă în `App` și nu într-un ecran;
- de ce ascultătorii sînt chemați prin `Handler`;
- canalul de notificare;
- de ce notificările nu vin cu aplicația închisă, adică ce ar fi adus Firebase.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 9: Commit**

`Android: notificarile live cu vibratie si lista lor`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 4: Ecranul de cursuri

**Cine scrie:** Tudor, ca repetiție a `NotificationsActivity`.

**Files:**
- Modify: `ui/CoursesActivity.java`, `activity_courses.xml`, `strings.xml`

**Interfaces:**
- Consumes: `ApiService.getCourses`, `ApiCallback`, meniul din Task 3.

- [ ] **Step 1: Tudor scrie codul**

Indicii, fără soluție:

- **Ecranul:**
  - sus rămâne „Bine ai venit, <nume>”, iar sub el vine o `ListView` cu cursurile;
  - pe primul rând stă numele, pe al doilea descrierea, sau nimic dacă lipsește;
  - lista goală arată „Niciun curs încă. Creează unul din web.”.
- **Încărcarea** se face în `onResume`, ca lista să se actualizeze când te întorci
  pe ecran.
- **Atingerea unui curs** arată deocamdată un `Toast` cu numele. Task 5 o leagă de
  documente.
- **Modelul de urmat:** `NotificationsActivity`, adică adapter-ul, `ApiCallback` și
  textul pentru lista goală.

- [ ] **Step 2: Build-ul**

Run: `./gradlew assembleDebug`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Tudor adaugă verificările A4.x și le face**

- A4.1 — cursurile create pe web apar, în ordinea numelui.
- A4.2 — creezi un curs pe web, apoi te întorci pe telefon din „Notificări” → cursul
  nou e în listă.
- A4.3 — atingi un curs → `Toast`-ul cu numele.
- A4.4 — ștergi token-ul tău din `auth_tokens` în Workbench, apoi revii pe ecranul
  cursurilor din „Notificări”, cu Back → ajungi la login. În Logcat, WebSocket-ul
  încearcă de cel mult 5 ori, apoi se oprește.

- [ ] **Step 4: Review, explicare, commit**

Claude revizuiește fără să rescrie. Tudor explică:

- ce cerere pleacă și pe ce fir;
- unde se întoarce răspunsul;
- ce face adapter-ul;
- ce se întâmplă la 401.

Commit-ul lui Tudor, apoi `git push`.

---

### Task 5: Documentele filtrate și rezumatul (operația 1)

**Cine scrie:** Claude.

**Files:**
- Create: `ui/DocumentsActivity.java`, `activity_documents.xml`,
  `ui/DocumentActivity.java`, `activity_document.xml`
- Modify: `CoursesActivity`, unde atingerea deschide `DocumentsActivity`;
  `AndroidManifest.xml`; `strings.xml`

**Interfaces:**
- Consumes: `getDocuments`, `getSummaries`, `getQuizzes`, `LiveSocket`.
- Produces:
  - **`DocumentsActivity`,** cu extras-urile `EXTRA_COURSE_ID` (long) și
    `EXTRA_COURSE_NAME`;
  - **`DocumentActivity`,** cu extras-urile `EXTRA_DOCUMENT_ID` și
    `EXTRA_DOCUMENT_TITLE`.

- [ ] **Step 1: Scrie cele două ecrane**

**`DocumentsActivity`:**

- Titlul e numele cursului.
- Un `Spinner` „Stare” are Toate, Gata, Se procesează și Eșuat. Fiecare schimbare
  cere `getDocuments(courseId, status)` din nou. Asta e view-ul filtrat al
  profesorului.
- Fiecare element arată titlul pe primul rând și „<stare> · <n> pagini” pe al
  doilea; la `FAILED`, mesajul de eroare.
- Atingerea unui document `READY` deschide `DocumentActivity`. Altfel apare `Toast`-ul
  „Documentul nu e gata.”.
- La `DOCUMENT_READY` și `DOCUMENT_FAILED` cu `data.courseId` egal, lista se
  reîncarcă.

**`DocumentActivity`:**

- O singură `ListView` cu quiz-urile `READY` ale documentului.
- Rezumatul e header-ul ei, prin `addHeaderView`:
  - „Rezumat”, apoi textul ultimului rezumat `READY` din `getSummaries`;
  - dacă nu există: „Niciun rezumat încă. Generează unul din web.”;
  - apoi titlul „Quiz-uri”.
- Fiecare quiz arată titlul pe primul rând și „<n> întrebări” pe al doilea.
- Atingerea unui quiz arată deocamdată un `Toast`. Task 6 o leagă de `QuizActivity`.
- Lista fără quiz-uri arată „Niciun quiz gata. Generează unul din web.”.
- La `SUMMARY_READY` și `QUIZ_READY` cu `data.documentId` egal, ecranul se
  reîncarcă.

- [ ] **Step 2: Build-ul**

Run: `./gradlew assembleDebug`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Adaugă verificările A5.x și le face Tudor**

- A5.1 — „SCD” → documentele lui; filtrul „Eșuat” → doar `scanat.pdf`.
- A5.2 — atingi `scanat.pdf` → „Documentul nu e gata.”.
- A5.3 — `text.pdf` → rezumatul „[AI fals]…” și quiz-urile gata.
- A5.4 — cu ecranul documentului deschis, generezi un quiz pe web → quiz-ul apare
  singur în listă, iar telefonul vibrează.

- [ ] **Step 4: Commit**

`Android: documentele filtrate si rezumatul`, cu `Co-Authored-By`, apoi `git push`.

---

### Task 6: Quiz-ul pe telefon (operația 2)

**Cine scrie:** Claude.

**Files:**
- Create: `quiz/QuizSession.java`, `ui/QuizActivity.java`, `activity_quiz.xml`
- Modify: `DocumentActivity`, unde atingerea deschide `QuizActivity`;
  `AndroidManifest.xml`, cu `QuizActivity` declarat cu
  `android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"` (D58)
- Create (test): `QuizSessionTest.java`

**Interfaces:**
- Consumes: `getQuiz`, `submitAttempt`, `QuizDetail`, `Question`,
  `SubmitAttemptRequest`, `AnswerRequest`, `AttemptResult`.
- Produces:
  - **`QuizSession(List<Question> questions, LocalDateTime startedAt)`,** cu metodele:
    - `Question current()`, `int index()`, `int total()`;
    - `void choose(String option, LocalDateTime now)`, cu `option` între A și D;
    - `String chosen()`, pentru întrebarea curentă;
    - `boolean canGoNext()`, adevărat dacă întrebarea curentă are răspuns;
    - `void next()`, `void previous()`;
    - `boolean isLast()`, `boolean allAnswered()`;
    - `SubmitAttemptRequest toRequest()`.
  - Orele din cerere au forma `yyyy-MM-dd'T'HH:mm:ss`, fără fus orar (D51).
  - **`QuizActivity`,** cu extras-ul `EXTRA_QUIZ_ID`.

- [ ] **Step 1: Scrie testul care pică**

```java
public class QuizSessionTest {
    LocalDateTime t0 = LocalDateTime.of(2026, 11, 5, 14, 30, 0);
    // trei întrebări, cu id-urile 11, 12, 13

    @Test public void startsAtFirstQuestion()                 // index 0, total 3, chosen() null, canGoNext false
    @Test public void choosingRecordsOptionAndTime()          // choose("B", t0.plusSeconds(20)) → chosen "B", canGoNext true
    @Test public void cannotAdvanceWithoutAnswer()            // next() fără răspuns → IllegalStateException
    @Test public void previousKeepsAnswers()                  // A, next, C, previous → chosen "A"; next → chosen "C"
    @Test public void changingAnswerUpdatesTime()             // choose A la t0+10 s, apoi B la t0+30 s → answeredAt "2026-11-05T14:30:30"
    @Test public void allAnsweredOnlyWhenEveryQuestionHasOne()
    @Test public void requestHasAllAnswersInOrderWithLocalTimes() {
        // A la +10 s, next, B la +20 s, next, D la +30 s
        SubmitAttemptRequest r = session.toRequest();
        assertEquals("2026-11-05T14:30:00", r.startedAt);
        assertEquals(3, r.answers.size());
        assertEquals(11L, (long) r.answers.get(0).questionId);
        assertEquals("D", r.answers.get(2).chosenOption);
        assertEquals("2026-11-05T14:30:30", r.answers.get(2).answeredAt);
    }
}
```

- [ ] **Step 2: Rulează și vezi că pică**

Run: `./gradlew testDebugUnitTest --tests "aistudyhub.android.quiz.QuizSessionTest"`
Expected: eroare de compilare.

- [ ] **Step 3: Scrie `QuizSession`**

Răspunsurile stau într-un `String[]` și un `LocalDateTime[]`, indexate ca
întrebările.

- [ ] **Step 4: Rulează testul și vezi că trece**

Run: `./gradlew testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Scrie `QuizActivity`**

- **La deschidere:** `getQuiz(id)`, apoi
  `new QuizSession(questions, LocalDateTime.now())`.
- **Ecranul:**
  - „Întrebarea <n> din <total>”, textul întrebării și un `RadioGroup` cu „A.
    <optionA>” … „D. <optionD>”;
  - butoanele „Înapoi” și „Următoarea”. Pe ultima întrebare, „Următoarea” devine
    „Trimite”;
  - „Următoarea” și „Trimite” sînt active doar cu răspuns ales.
- **La „Trimite”:** butonul se dezactivează, apoi pleacă `submitAttempt(id, session.toRequest())`.
- **Rezultatul,** în același ecran, cu întrebările ascunse:
  - „Scor: <score> din <total>”;
  - o listă cu, la fiecare întrebare: textul, „Ai ales <X> · Corect: <Y>”, cu verde
    sau roșu, și explicația;
  - butonul „Gata”, care închide ecranul.

- [ ] **Step 6: Build-ul**

Run: `./gradlew assembleDebug testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Adaugă verificările A6.x și le face Tudor**

- A6.1 — deschizi un quiz de 5 întrebări → „Întrebarea 1 din 5”, iar „Următoarea” e
  inactivă până alegi.
- A6.2 — „Înapoi” păstrează răspunsul ales.
- A6.3 — la final, „Trimite” → scorul și corecturile cu explicații.
- A6.4 — la întrebarea 3 rotești telefonul → rămâi la întrebarea 3, cu răspunsurile
  de dinainte.
- A6.5 — după trimitere, pe web, la „Progres”, încercarea apare fără refresh (spec
  §14, pasul 5).
- A6.6 — dublu-atingere rapidă pe „Trimite” → în istoricul de pe web apare o singură
  încercare.

- [ ] **Step 8: Explicația**

Se adaugă în `docs/explicatii/android.md`:

- `QuizSession` ca logică fără ecran, testată fără telefon, ca `Grader` de pe server;
- de ce `configChanges`;
- cum ajunge scorul de pe telefon pe web: REST, `ATTEMPT_GRADED`, WebSocket.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 9: Commit**

`Android: quiz-ul cu o intrebare pe ecran si scorul`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 7: Prin hotspot, ghidul și verificarea fazei 3

**Cine face:** Tudor configurează laptopul și rulează lista. Claude scrie ghidul și
jurnalul.

**Files:**
- Create: `docs\ghid-instalare.md`, cu secțiunea „Android și conexiunea”
- Modify: `docs\verificare-android.md`, `docs\jurnal.md`
- Create: `docs\design\2026-10-20-ai-study-hub-faza-3.md`, o copie a planului (D30)
- Modify, în AIS-OS: `Facultate\ai-study-hub\CLAUDE.md`, `Facultate\memory\stare.md`

- [ ] **Step 1: Tudor deschide portul 8083 în firewall**

1. Start, scrii „PowerShell”, apoi clic dreapta → **Run as administrator**.
2. Rulezi:
   `New-NetFirewallRule -DisplayName "AI Study Hub 8083" -Direction Inbound -Protocol TCP -LocalPort 8083 -Action Allow -Profile Private,Public`
3. Trimiți ce afișează.

Expected: un bloc cu `DisplayName : AI Study Hub 8083` și `Enabled : True`.

- [ ] **Step 2: Tudor pornește hotspot-ul și leagă telefonul**

1. **Setări → Rețea și internet → Hotspot mobil**, pe pornit.
2. Pe telefon te conectezi la rețeaua laptopului.
3. Scoți cablul USB.
4. În aplicație: „Ieșire”, apoi adresa `192.168.137.1:8083` și login.

Expected: A7.1 — login reușit, cursurile apar. A7.2 — cu hotspot-ul oprit, login-ul
arată „Serverul nu răspunde.” în cel mult 10 secunde.

- [ ] **Step 3: Wi-Fi-ul de acasă**

1. Claude rulează `ipconfig` și găsește IPv4-ul laptopului pe Wi-Fi.
2. Tudor pune adresa `<IP>:8083` în aplicație.

Expected: A7.3 — login reușit. Dacă rețeaua de acasă e „Publică”, regula de la
pasul 1 o acoperă oricum.

- [ ] **Step 4: Demo-ul întreg din spec §14**

Pe laptop urci un PDF și ceri un quiz. Telefonul, prin hotspot, vibrează. Rezolvi
quiz-ul pe telefon, iar scorul apare pe web, la „Progres”.
Expected: A7.4 — toți cei cinci pași merg fără refresh și fără cablu.

- [ ] **Step 5: Lista întreagă**

Tudor face toate verificările din `docs\verificare-android.md`, de la A1.1 la A7.4,
prin hotspot. Ce pică se repară în task-ul care o deține.

- [ ] **Step 6: Ghidul de instalare, secțiunea Android**

`docs/ghid-instalare.md` are, deocamdată, secțiunea „Android și conexiunea”:

- Android Studio;
- depanarea USB;
- comanda de firewall de la pasul 1;
- hotspot-ul cu `192.168.137.1`;
- Wi-Fi-ul de acasă, cu `ipconfig`;
- rezerva prin cablu: `adb reverse tcp:8083 tcp:8083` și adresa `localhost:8083`.

Restul ghidului vine la faza 5.

- [ ] **Step 7: Tudor explică înapoi**

Cu cele trei operații ale profesorului, pe rând: ce ecran, ce cerere, pe ce fir,
cum ajunge rezultatul înapoi.

- [ ] **Step 8: Jurnalul**

`docs/jurnal.md`, secțiunea `## Faza 3 · Android · <data>`, cu cele patru paragrafe.
Aici se notează și versiunile alese de wizard: AGP, Gradle, `compileSdk`.

- [ ] **Step 9: Commit și push**

`Faza 3: Android prin hotspot, ghidul si jurnalul`, cu `Co-Authored-By`, apoi
`git push`.

- [ ] **Step 10: AIS-OS**

- **`Facultate\ai-study-hub\CLAUDE.md`:** la A, faza 3 gata; la C, versiunea
  Android a telefonului și `minSdk` confirmat.
- **`Facultate\memory\stare.md`:** pasul următor e faza 4, AI-ul real.

Commit în AIS-OS, doar pe aceste fișiere.

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
