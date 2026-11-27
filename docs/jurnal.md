# Jurnal — AI Study Hub

Pe faze: ce s-a construit, cine a scris ce, ce e de studiat și ce întrebări au
rămas deschise.

## Faza 0 · Pregătirea · 2026-11-09

**Ce s-a construit.** Șase pași, fără cod de produs:

1. **Maven reparat** (18 octombrie). Era instalat din arhiva de surse, iar `Path`
   ducea la ea. Acum e Maven 3.10.0, din arhiva `-bin.zip`, cu SHA-512 verificat,
   iar `mvn --version` merge.
2. **MySQL pregătit** (18 octombrie). Contul `tudor@localhost` are drepturi doar
   pe baza `bazadate`, iar MySQL 8.4 rulează ca serviciul `MySQL84`, pe 3306.
3. **Proiectul mutat** (18 octombrie). Scheletul generat la ora 2 a ajuns în
   `server/`, ca `aistudyhub:server`, cu pachetul `aistudyhub.server` și clasa
   `ServerApplication`.
4. **Parola scoasă din cod** (9 noiembrie). A trecut din `application.properties`
   în `server/application-local.properties`, ignorat de git, importat cu
   `spring.config.import`. Exemplul de completat e
   `application-local.example.properties`. Tot atunci s-a adăugat
   `spring.jpa.open-in-view=false`. Verificat: fără fișierul local, MySQL spune
   `using password: NO`; cu BOM la începutul fișierului, serverul pornește la fel.
5. **Pornirea din IntelliJ** (9 noiembrie). `Started ServerApplication in 4.767
   seconds`, pe portul 8083, cu folderul de lucru `server\`.
6. **Git și GitHub** (9 noiembrie). Repo-ul e la rădăcina `SCD-Proiect/`, pe
   branch-ul `main`, urcat în repo-ul privat
   https://github.com/tudorraducristian/AIStudyHub. Înainte de primul commit s-a
   verificat că parola nu e în niciun fișier urcat.

**Cine a scris ce.**

- **Tudor:** contul de MySQL, pornirea serverului din IntelliJ și numele
  repo-ului, `AIStudyHub`. La explicația pornirii a răspuns la două întrebări:
  - unde sunt setările serverului. A dat întâi contul de GitHub,
    `tudorraducristian`, în locul contului de MySQL, `tudor`, apoi a văzut
    diferența;
  - de ce stă parola în alt fișier: „ca să nu fie găsită pe git”.
- **Claude:** repararea lui Maven, mutarea proiectului, scoaterea parolei cu
  verificările ei, repo-ul și explicația din `docs/explicatii/pornirea-serverului.md`.

**De studiat.**

- `docs/explicatii/pornirea-serverului.md`, mai ales tabelul cu cei 9 pași și
  rândul din log pentru fiecare.
- `server/src/main/resources/application.properties`, linie cu linie.
- Diferența dintre cele două conturi: `tudorraducristian` pe GitHub, pentru cod,
  și `tudor` în MySQL, pentru date.

**Întrebări deschise.**

- Ce face serverul după ce citește setările, până la `Started ServerApplication`:
  conexiunea la MySQL („sună la depozit”) și pornirea lui Tomcat pe 8083
  („descuie ușa”). Tudor n-a explicat încă partea asta; se reia înainte de
  faza 1.
- Ce e injecția de dependențe. Se vede pe cod abia în faza 1, când controller-ul
  primește service-ul.

## Faza 1 · Serverul · 2026-11-09

**Ce s-a construit.** Tot API-ul din spec §5, pe AI-ul fals:

- **28 de endpoint-uri:** 3 de cont, 18 CRUD și 7 complexe, dintre care 2 cu
  query custom. Toate sunt în colecția Postman, `docs/postman/`.
- **Autentificarea scrisă de noi:** BCrypt, un token de 43 de caractere valabil 7
  zile și `AuthInterceptor`. Resursa altui utilizator răspunde cu 404.
- **Lucrul în fundal:** extragerea textului din PDF, rezumatul, răspunsul din chat
  și quiz-ul, pe 2 fire, cu rezultatul trimis pe WebSocket. La pornire, ce a
  rămas `PROCESSING` trece pe `FAILED`.
- **Quiz-ul:** validat, cu o reîncercare. Baremul se vede abia după predare, iar
  notarea e salvată într-o tranzacție.
- **Ștergerea în cascadă** o face MySQL, prin `@OnDelete`. Fișierele PDF se șterg
  odată cu documentul sau cu cursul.
- **Testele:** 92 de teste automate pe logică, toate trec. Trei dintre ele rulează
  pe H2: cascada, query-urile custom și recuperarea la pornire.
- **Verificarea de la cap la coadă,** pe 9 noiembrie, cu un script care face
  aceleași cereri ca în Postman:
  - toate cele 28 de endpoint-uri răspund cu codul din spec;
  - pe WebSocket au venit toate cele 9 tipuri de eveniment, inclusiv cele de
    eșec, cu PDF-ul care conține `EROARE-AI`;
  - Bob primește 404 la toate resursele Anei;
  - în bază nu a rămas nimic `PROCESSING`.

**Cine a scris ce.**

- **Claude a scris tot codul fazei 1,** inclusiv repetițiile pe care planul i le
  dădea lui Tudor: Task-urile 7–11, 13, `GET /attempts` și întrebările slabe.
  Decizia e a lui Tudor, din 9 noiembrie: „hai să învățăm la final”. Commit-urile
  sunt de la `bf0847f` la `57bab43`, toate cu `Co-Authored-By`.
- **Tudor:** a aprobat descărcările de la Task 1 și a hotărât schimbarea metodei.
  Pe 9 noiembrie, în `GlobalExceptionHandlerTest` au apărut două teste noi, pentru
  404 și 405, iar Claude a scris codul care le face să treacă.
- **Încă nefăcute de Tudor:** cele trei PDF-uri din Notepad, rularea colecției în
  Postman, cele patru întrebări pe endpoint-uri și exercițiul de modificare live
  din spec §11.

**De studiat**, în ordinea asta:

1. `docs/explicatii/drumul-cererii.md`, cu `course/`: tiparul 1, CRUD-ul;
2. `docs/explicatii/autentificarea.md`, cu `auth/`: tiparul 3;
3. `docs/explicatii/lucrul-in-fundal.md`, cu `document/DocumentProcessor.java`:
   tiparul 2, cel mai important;
4. `docs/explicatii/websocket-si-notificari.md`, cu `websocket/`;
5. `docs/explicatii/quiz-ul-generat.md`, cu `quiz/QuizWorker.java` și
   `QuizValidator.java`;
6. `docs/explicatii/notarea.md`, cu `attempt/Grader.java`: tiparul 4;
7. `docs/explicatii/query-urile-custom.md`, cu `progress/ProgressRepository.java`:
   tiparul 5.

Repetițiile, ca exercițiu de citit după fiecare tipar: `document/` (listă,
detaliu, ștergere), `notification/`, `summary/`, `conversation/`, lista de
quiz-uri și `GET /attempts`.

**Întrebări deschise.**

- Toată partea de învățat a fazei 1 rămâne pentru final, la cererea lui Tudor:
  explicațiile de mai sus, cele patru întrebări din spec §11 pe un endpoint CRUD,
  unul complex și unul custom, și exercițiul de modificare live.
- Cele trei PDF-uri de test din `docs/pdf-test/` lipsesc din repo. Verificările au
  folosit PDF-uri echivalente, generate de Claude în afara repo-ului.
- Comanda `curl` din plan pentru `/ws` folosește o cheie `Sec-WebSocket-Key` de
  13 octeți, iar Tomcat cere 16. Cu o cheie corectă, conexiunea se deschide (101).

## Faza 2 · Web-ul · 2026-11-09

**Ce s-a construit.** Aplicația web în Vue 3, cu Vuetify și Vite, în `web/`:

- **Cele 8 pagini din spec §7.2:** login, cursuri, pagina cursului, pagina
  documentului cu tab-urile Rezumat, Chat și Quiz-uri, rezolvarea quiz-ului, toate
  quiz-urile, progresul și notificările. Clopoțelul stă în bara de sus.
- **Toate cele 12 funcții din spec §7.3,** cu cele 4 complexe. Tabelul e în
  `docs/verificare-web.md`.
- **Infrastructura:** `api.js` pentru toate cele 28 de cereri, cu token-ul pus
  automat și cu 401 care duce la login; `ws.js` pentru linia live, cu reconectare
  oprită după 5 încercări; router-ul cu garda de login.
- **Verificarea:** toate rândurile din `docs/verificare-web.md`, de la W1 la W11,
  plus demo-ul din spec §14, au fost rulate de Claude într-un Chrome fără
  fereastră, condus din script. Toate trec, fără erori în Console. Rândurile
  rămân nebifate pentru verificarea lui Tudor în browser.
- **Reparat pe drum,** găsit la verificare:
  - bara de sus apărea o clipă și pe login, iar clopoțelul cerea notificările fără
    token, cu un 401 roșu în Console;
  - după un refresh se pierdeau evenimentele live trimise până la reconectare,
    așa că paginile se reîncarcă acum la fiecare reconectare;
  - câmpul „Număr de întrebări” tăia 11 la 10 fără mesaj și pleca un quiz nou.
    Acum apare „Quiz-ul are între 3 și 10 întrebări.” și nu pleacă nicio cerere;
  - lipsea `favicon`, care dădea un 404 roșu.

**Cine a scris ce.**

- **Claude a scris toate paginile,** inclusiv cele pe care planul i le dădea lui
  Tudor: pagina documentului cu rezumatul, tab-ul de quiz-uri, toate quiz-urile,
  progresul și notificările. Decizia e a lui Tudor, din 9 noiembrie: „hai să
  învățăm la final”. Commit-urile sunt de la `b12c6b1` la `5675905`.
- **Tudor:** a aprobat instalarea. OneDrive nu rula, deci n-a fost nevoie de
  pauză.

**De studiat**, în ordinea asta:

1. `docs/explicatii/api-si-rutare.md`, cu `web/src/api.js` și `router.js`;
2. `docs/explicatii/componente-vue.md`, cu `CoursesPage.vue` și `ConfirmDialog.vue`,
   apoi partea despre formularul în două etape, cu `QuizSolvePage.vue`;
3. `docs/explicatii/live-pe-web.md`, cu `ws.js`, `CoursePage.vue` și `ChatTab.vue`.

Repetițiile, de citit după model: `SummaryTab.vue` și `QuizzesTab.vue` după
`CoursePage.vue`; `QuizzesPage.vue`, `ProgressPage.vue` și
`NotificationsPage.vue` după `CoursesPage.vue`.

**Întrebări deschise.**

- Toată partea de învățat a fazei 2 rămâne pentru final: explicarea a două pagini
  (ce endpoint-uri cheamă, ce ține în `data()`, la ce evenimente reacționează, ce
  se întâmplă la 401) și exercițiul de modificare live.
- Rularea listei din `docs/verificare-web.md` de mână, în browser, cu cele trei
  PDF-uri de test făcute de Tudor.
- IDE-ul pentru web nu e ales încă; se alege la ora de Vue.


## Faza 3 · Android · 2026-11-10

**Ce s-a construit.** Aplicația Android în Java, cu ecrane XML, în `android/`:

- **Cele 3 operații din spec §8.2:** cursurile și documentele filtrate după stare,
  cu rezumatul (view filtrat); quiz-ul cu o întrebare pe ecran și scorul (send
  data); notificările live cu vibrație, plus lista lor (notifications).
- **Infrastructura:** Retrofit cu `ApiCallback`, care tratează erorile și 401;
  `LiveSocket` pe WebSocket, ținut în `App`, cu reconectare oprită după 5 eșecuri;
  `QuizSession`, `ServerAddress` și `ReconnectPolicy`, testate cu JUnit (16 teste).
- **Versiunile alese de wizard:** AGP 9.5.1, Gradle 9.6.0, `compileSdk` și
  `targetSdk` 37, `minSdk` 26. Telefonul de test: Samsung Galaxy S24 (SM-S921B), cu
  Android 17.
- **Verificarea:** rândurile din `docs/verificare-android.md` le-a rulat Claude pe
  telefonul real, prin `adb`: atingeri, capturi de ecran, `dumpsys` și `logcat`.
  Atingerile din A3 le-a făcut Tudor. Ce rămâne de văzut e marcat la fiecare rând.
- **Reparat pe drum,** găsit la verificare:
  - **în server:** textul extras, rezumatul și mesajele de chat erau `tinytext` în
    MySQL, adică maximum 255 de octeți, deci orice PDF real pica. Hibernate 7 face
    asta din `@Lob String`. Acum sunt `LONGTEXT` (D41), cu
    `LongTextColumnsTest`, iar coloanele din `bazadate` au fost lărgite cu
    `ALTER TABLE`;
  - **edge-to-edge:** cu `targetSdk` 37, bara de sus a temei acoperea primul câmp.
    Fiecare ecran are acum bara lui, `layout/toolbar.xml`;
  - **înghețarea din fundal:** Android 14+ îngheață aplicația la câteva secunde după
    ce iese de pe ecran, deci notificările nu mai veneau. Tudor a ales un serviciu
    în prim-plan, `LiveService`. Fără el, au ajuns 1 din 4 evenimente; cu el, 4 din 4;
  - **rețeaua locală:** Android 17 cere permisiunea `ACCESS_LOCAL_NETWORK` ca o
    aplicație să ajungă la o adresă din rețea, cum e hotspot-ul. Se cere la „Intră”;
  - **firewall-ul:** Tudor a pus regula pentru portul 8083. Mai există o regulă de
    blocare pentru Java-ul Adoptium. IntelliJ folosește alt JDK, permis, deci nu
    contează la prezentare. E notată în `docs/ghid-instalare.md`.

**Cine a scris ce.**

- **Claude a scris tot codul Android,** inclusiv ecranul de cursuri, pe care planul
  i-l dădea lui Tudor ca repetiție. Decizia e a lui Tudor, din 9 noiembrie: „hai
  să învățăm la final”. Commit-urile sunt de la `e352e80` la `65a917f`.
- **Tudor:** a creat proiectul cu wizard-ul (`eec961b`), a legat telefonul, a pus
  regula de firewall și hotspot-ul, a ales serviciul în prim-plan și a făcut
  verificările A3.3–A3.6.

**De studiat**, în ordinea asta:

1. `docs/explicatii/android.md`, începutul, cu `LoginActivity`, `ApiClient`,
   `ApiCallback` și `Session`;
2. partea despre notificări, cu `LiveSocket`, `NotificationHelper`, `LiveService`
   și `NotificationsActivity`;
3. partea despre quiz, cu `QuizSession` și testul ei, apoi `QuizActivity`.

Ecranele de citit după model: `CoursesActivity`, `DocumentsActivity` și
`DocumentActivity`, după `NotificationsActivity`.

**Întrebări deschise.**

- Partea de învățat a fazei 3 rămâne pentru final: cele trei operații explicate pe
  rând (ce ecran, ce cerere, pe ce fir, cum ajunge rezultatul înapoi).
- A7.2, A7.3, A7.4 și A6.5 le-a văzut Tudor pe 10 noiembrie. Rămân de văzut
  rândurile cu `text.pdf` și `scanat.pdf` din A5 și bifele rândurilor verificate
  de Claude.
- Contul de test `android@test.ro`, cu parola `parola123`, și cursurile lui au fost
  create pentru verificări. Pot rămâne sau pot fi șterse înainte de prezentare.

## Faza 4 · AI-ul real · 2026-11-11

**Ce s-a construit.** `OllamaClient`, a doua implementare a `AiClient`, lângă
`FakeAiClient`, aleasă cu `app.ai.provider`:

- **Ollama 0.40.16,** instalat cu winget, cu `gemma3:1b` și `gemma3:4b`. Serverul
  cheamă `POST /api/chat`, cu `num_ctx` explicit, `keep_alive: "30m"` și, la quiz,
  schema JSON în `format`.
- **Măsurarea** (`OllamaBenchmarkTest`, sărit în suita normală) pe 3 PDF-uri de
  curs, cu 12.000 și 8.000 de caractere. Rezultatele: `docs/masurare-ai.md`.
- **Alegerea lui Tudor,** pe 10 noiembrie: `gemma3:4b`, 8.000 de caractere,
  `num_ctx` 8.192, timeout 300 s. Niciun model nu trece pragurile de timp din D63
  pe laptop; Tudor a ales calitatea rezumatelor.
- **Prompturile:** documentul primul, în mesajul `system`, identic la rezumat,
  quiz și chat, ca Ollama să refolosească citirea. Chat-ul a scăzut de la 49–85 s
  la 8–16 s. Regulile comune stau o singură dată.
- **Limba:** `DocumentLanguage` ghicește româna sau engleza și o spune pe nume în
  prompt, după ce quiz-ul pe manualul în engleză a ieșit o dată în română și o
  dată în poloneză.
- **Curățarea textului,** `compact()`: fără ea, `gemma3` copia rândurile goale din
  PDF până la „token repeat limit reached”.
- **Testele:** 112, dintre care 1 sărit (măsurarea). Toate trec pe 11 noiembrie.

**Verificarea, pe 11 noiembrie** (`docs/verificare-web.md`, „Faza 4”):

- **W12.1–W12.6,** făcute de Tudor în browser: rezumat, quiz, chat, refuzul la o
  întrebare din afara documentului, limba la manualul în engleză și limita de
  text. Toate trec.
- **Limită cunoscută (W12.5):** la o întrebare în română pe manualul în engleză,
  modelul a înțeles greșit întrebarea și a refuzat pe nedrept; în engleză, a
  răspuns bine. Tudor a hotărât s-o păstreze ca limită: la prezentare, întrebarea
  se pune în limba documentului.
- **W12.7–W12.9 și priza,** verificate de Claude prin API: cu Ollama oprit,
  rezumatul și quiz-ul trec pe `FAILED` cu notificare, chat-ul trimite
  `CHAT_FAILED`, serverul nu cade; repornit, rezumatul merge în 61 s. Cu
  `app.ai.provider=fake`, aplicația merge cu „[AI fals]” fără altă schimbare.
- **Amânat: A8.1,** demo-ul din spec §14 cu AI-ul real și telefonul prin hotspot,
  la cererea lui Tudor. Se face în faza 5, înainte de prezentare.
- **Hotspot-ul:** serverul pornit din terminal trebuie să folosească
  `C:\Program Files\Java\jdk-21` (`JAVA_HOME`), altfel regula de blocare pentru
  Java-ul Adoptium oprește telefonul (`docs/ghid-instalare.md`).

**Cine a scris ce.**

- **Claude:** `OllamaClient`, testele lui, `OllamaBenchmarkTest`, prompturile,
  `DocumentLanguage` și explicația. Commit-urile de la `28df23a` la `5c36182`.
  Prompturile, pe care planul i le dădea lui Tudor, le-a scris Claude, după
  decizia lui Tudor din 9 noiembrie de a învăța la final.
- **Tudor:** a aprobat descărcările, a adus PDF-urile de curs, a ales modelul și
  limita, a hotărât fără a patra măsurare și a făcut W12.1–W12.6.

**De studiat:** `docs/explicatii/ai-ul-real.md`, în ordinea ei: rolurile
mesajelor, contextul, `format` cu schemă, `temperature`, de ce fără RAG. Apoi
`OllamaClient`, de sus în jos.

**Întrebări deschise.**

- A8.1, de făcut în faza 5, cu încălzirea și cu timpii notați aici.
- Explicația „Claude îi explică, Tudor explică înapoi” rămâne pentru final, după
  decizia din 9 noiembrie.
- La scorul 0 din 5, caseta scorului rămâne verde, cu bifă. Mic, de web, nu de AI.
- Contul de test `verificare-*@test.local`, cu cursul „Verificare faza 4”, a fost
  creat pentru W12.7–W12.9. Poate fi șters înainte de prezentare.
