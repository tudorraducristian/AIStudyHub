# AI Study Hub: proiectul de SCD — design

*Scris: 2026-10-20 · Owner: Tudor · Stare: scris, așteaptă aprobarea lui Tudor*

*Numele fișierului poartă data de 3 octombrie, fiindcă e deja citat așa în
`2026-10-03-ai-study-hub-cerinte.md`. Spec-ul e scris pe 20 octombrie.*

---

## Cum se citește

Fiecare secțiune începe pe înțeles, cu o frază, o analogie și cât de greu e de
explicat la prezentare. Abia după aceea vine partea tehnică.

Deciziile sînt numerotate de la D1 la D73; D39–D47 sînt adăugate la planul fazei 1,
D48–D53 la planul fazei 2, D54–D61 la planul fazei 3, D62–D68 la planul fazei 4,
iar D69–D73 la planul fazei 5.
Lângă fiecare scrie cine a hotărât:

- **Tudor**, în brainstorming sau pe 20 octombrie;
- **designul** din 3 octombrie, aprobat de Tudor secțiune cu secțiune;
- **Claude**, adică alegeri tehnice făcute la scrierea spec-ului. Pe acestea le
  verifici la citire.

**Ordinea de prioritate:**

1. README-ul profesorului rămâne sursa de adevăr pentru minime:
   `2026-10-03-ai-study-hub-cerinte-profesor.md`. Dacă spec-ul ar coborî sub un
   minim, câștigă README-ul.
2. Spec-ul ăsta bate designul din
   `sesiuni\2026-10-03-ai-study-hub-brainstorming.md` și promptul ChatGPT din
   `2026-10-03-ai-study-hub-cerinte.md`. Designul rămâne ca istoric.

Planurile vin separat, câte unul pe fază, începând cu serverul.

---

## 1 · Contextul

**Pe înțeles.** Studentul își organizează cursurile și urcă PDF-urile. Un AI
care rulează pe laptop îi face rezumate, îi răspunde la întrebări despre
document și îi dă quiz-uri. Progresul îl vede pe web și pe telefon.

**Analogia.** E o bibliotecă personală cu un meditator.

- **Rafturile** sînt cursurile, iar **cărțile** sînt PDF-urile.
- **Meditatorul** e AI-ul. Are timp să citească doar primele pagini din fiecare
  carte. Face fișe (rezumatele), răspunde la întrebări (chat-ul) și dă
  extemporale (quiz-urile).
- **Catalogul** ține notele de la extemporale, adică progresul.
- **Bibliotecarul** e serverul: singurul care vorbește cu meditatorul, cu
  arhiva și cu catalogul.
- **Browserul și telefonul** sînt două ghișee la același bibliotecar.

**Cât de greu e de explicat:** mediu. Fiecare piesă luată separat e simplă.
Greul stă în cele patru lucruri care se întâmplă în fundal și ajung înapoi pe
WebSocket (§6.3, §6.4).

**De ce există.** E proiectul cerut la SCD, după repo-ul profesorului,
https://github.com/cuibus/SCDproiect1. E și proiect de învățare. Profesorul a
cerut AI coding, nu vibe coding, iar Tudor vrea să poată explica tot până la
finalul semestrului.

**„Gata” înseamnă:**

- prezentarea înainte de vacanța de iarnă, pentru bonusul de 1p;
- fazele 0–5 terminate (§10);
- fiecare minim al profesorului bifat în `docs\checklist-cerinte.md` (§9).

**Ce e pe disc la 20 octombrie, verificat:**

- **`SCD-Proiect\server\`** e scheletul generat la oră:
  - Spring Boot 4.1.1, Java 21 și Maven;
  - dependențele `spring-boot-starter-data-jpa`, `-webmvc`, `mysql-connector-j`
    și `lombok`, plus starter-ele de test `-data-jpa-test` și `-webmvc-test`;
  - pachetul `aistudyhub.server`, cu `ServerApplication` și cu `pkg`. `pkg` are
    trei clase goale, iar `PackageRepository` e scris ca `class`;
  - `application.properties`: baza `bazadate` pe 3306, cu
    `createDatabaseIfNotExist`, userul `tudor`, `ddl-auto=update` și portul
    8083. Parola stă acolo în clar.
- **Lipsesc încă:** git-ul, apoi `web\`, `android\` și `docs\`.
- **Instalate:** Java 21.0.6, Maven 3.10.0, Node 24.14, Git 2.48 și MySQL 8.4,
  ca serviciul `MySQL84`.
- **Neinstalate:** Ollama și Android Studio, inclusiv `adb`.
- **Laptopul:** i7-1355U, 32 GB RAM, fără placă video dedicată.

---

## 2 · Deciziile

| # | Decizia | Cine | Alternativele respinse |
|---|---|---|---|
| D1 | **Proiectul e și de învățare. Metoda e mixtă (§11):** primul exemplu din fiecare tipar îl scrie și îl explică Claude, iar repetițiile le scrie Tudor | design | Claude scrie tot, adică vibe coding, contrar cererii profesorului; Tudor scrie tot, prea lent lângă RC și licență |
| D2 | **Monolit Spring Boot,** cu AI-ul izolat în pachetul `ai` și folosit doar prin interfața `AiClient` | design | microservicii de la început, care triplează complexitatea înainte de minime. Microserviciul de AI rămâne un bonus posibil, de decis în decembrie |
| D3 | **Spring Boot 4.1 și Java 21,** în loc de 3.3.4 și Java 23, cum are profesorul | design | linia 3, care nu mai primește patch-uri din 30 iunie 2026 |
| D4 | **Serverul se scrie în IntelliJ,** ca la oră. IDE-ul pentru web se alege la ora de Vue, iar Android Studio servește doar `android\`. Totul rulează și din terminal | design, schimbat pe 18 oct. | VS Code pentru server, aprobat inițial, dar profesorul lucrează în IntelliJ; totul în VS Code, fără suport pentru Android |
| D5 | **Autentificarea e scrisă de noi:** parola ca hash BCrypt, un token aleator în `auth_tokens`, câte unul pe dispozitiv, și un interceptor (§6.2) | design | fără autentificare, care face aplicația de un singur om; Spring Security cu JWT, magie greu de explicat |
| D6 | **AI-ul e Ollama local.** Modelul stă în configurație și se alege la faza 4, prin măsurare: `gemma3:1b` contra un model de ~4B | design | doar `gemma3:1b`, cu quiz-uri slabe; AI în cloud, care cere cheie, internet și bani și se abate de la curs |
| D7 | **Fără RAG.** Textul extras din PDF intră direct în prompt, tăiat la o limită configurabilă, iar interfața arată cât a văzut AI-ul | design | RAG cu embeddings, un strat de explicat fără câștig |
| D8 | **Lucrul greu rulează în fundal,** cu `@Async` pe 2 fire. Rezultatul vine pe un WebSocket simplu, fără STOMP | design | STOMP și WebFlux, straturi de explicat în plus |
| D9 | **Baza are 12 tabele,** fără `StudySession` (§4) | design | `StudySession`: o sesiune neînchisă rămâne inconsistentă. Progresul se calculează din încercări |
| D10 | **API-ul are 28 de endpoint-uri:** 18 CRUD, 3 de cont și 7 complexe, dintre care 2 cu query custom (§5) | design | lista de 41; Tudor a cerut cât mai puține |
| D11 | **Prin API circulă doar DTO-uri,** scrise ca `record`-uri. Ce intră are `@Valid` | design | entitățile trimise direct, care scot hash-ul parolei și fac bucle în JSON |
| D12 | **Stilul codului: injecție prin constructor și `@Getter`/`@Setter` pe entități, peste tot.** Ce se scrie la oră după profesor se rescrie așa când intră în proiect | **Tudor, 20 oct.** | `@Autowired` pe câmp și `@Data`, ca la profesor. `@Data` intră în buclă pe relații, iar câmpul injectat ascunde dependențele și nu se poate completa cu un simplu `new` în teste. Respins și stilul amestecat |
| D13 | **Web-ul:** Vue 3 cu Vuetify, creat cu Vite. Componentele se scriu cu `data()` și `methods`, ca la profesor. Vue Router pentru pagini, iar Axios stă, cu adresa și token-ul, într-un singur `api.js`. Interfața e în română, codul în engleză | design | Vue CLI, care nu mai e dezvoltat; adresa serverului copiată în fiecare componentă; o bibliotecă de grafice |
| D14 | **Android:** Java cu ecrane XML, Retrofit, iar token-ul stă în `SharedPreferences` | design | Kotlin cu Compose, adică un al doilea limbaj; Firebase, pentru notificări cu aplicația închisă |
| D15 | **PDF-urile stau pe disc,** în `server\uploads\`, în afara git-ului. În bază intră calea și textul extras. Se citesc cu Apache PDFBox. Se primește doar PDF, de maximum 20 MB | design | — |
| D16 | **Numărul de întrebări al unui quiz îl alege utilizatorul,** între 3 și 10. Implicit e 5 | **Tudor, 20 oct.** | fix 5; fix 10 |
| D17 | **Baremul e ascuns.** `GET /quizzes/{id}` trimite întrebările fără răspunsul corect și fără explicație. Ele vin abia în rezultatul încercării | **Tudor, 20 oct.** | răspunsurile odată cu întrebările, la vedere în F12 și în Postman |
| D18 | **Teste automate doar pe logică,** cu JUnit și Mockito, iar query-urile pe H2. La logică, testul se scrie înaintea codului. Ecranele se verifică de mână, după o listă (§12) | design | teste pe ecrane, scumpe și fragile pentru câștigul lor |
| D19 | **Claude Code în loc de Copilot,** spus deschis la prezentare. Rămâne așa dacă profesorul nu cere altfel | design | — |
| D20 | **Parola de MySQL stă într-un fișier local exclus din git,** importat cu `spring.config.import`. În repo stă un exemplu de completat (§6.6) | Claude | parola în `application.properties`, care ar intra în istoricul git |
| D21 | **Porturile:** MySQL pe 3306, serverul pe 8083 (amândouă hotărâte pe 18 octombrie), web-ul pe 5173, portul implicit al Vite. CORS e deschis doar pentru `http://localhost:5173` | Claude, pentru web și CORS | alt port pentru web, care ar cere configurare în Vite fără niciun câștig; CORS deschis pentru orice adresă |
| D22 | **Token-ul e valabil 7 zile,** configurabil. La expirare, cererea primește 401, iar token-ul se șterge | Claude | token fără expirare; 24 de ore, care pe telefon cere login aproape zilnic |
| D23 | **La chat, modelul primește ultimele 10 mesaje din conversație,** configurabil | Claude | toată conversația, care depășește repede contextul unui model mic |
| D24 | **Rezumatele eșuate rămân în istoric,** marcate „eșuat”, cu buton de reîncercare | Claude | rezumatele eșuate ascunse, adică rânduri în bază pe care utilizatorul nu le vede |
| D25 | **La pornirea serverului, tot ce a rămas `PROCESSING` trece pe `FAILED`** (§6.3) | Claude | rânduri blocate pentru totdeauna după o oprire, care ar cere editare manuală în bază |
| D26 | **Datele altui utilizator răspund cu 404, nu cu 403** | Claude | 403, care confirmă că resursa există |
| D27 | **Coloana pentru „citită” se numește `is_read`,** fiindcă `READ` e cuvânt rezervat în MySQL | Claude | `read`, pe care MySQL l-ar refuza la crearea tabelului |
| D28 | **Notificările salvate în tabel sînt doar cele care merită clopoțelul.** Răspunsul AI din chat vine tot pe WebSocket, dar nu se salvează ca notificare, fiindcă mesajul lui e deja în `chat_messages` (§6.4) | Claude | fiecare răspuns din chat ca notificare, care umple clopoțelul |
| D29 | **Diagramele-text se scriu în Mermaid,** iar use-case-ul se desenează în draw.io (§13) | Claude, pentru Mermaid | PlantUML, pe care GitHub nu-l afișează |
| D30 | **Un singur repo, în `SCD-Proiect\`,** privat pe GitHub, cu numele `AIStudyHub`: https://github.com/tudorraducristian/AIStudyHub. Numele l-a ales Tudor pe 9 noiembrie, în locul lui `ai-study-hub`. Spec-ul și planurile au copii în `docs\design\`. Originalele rămân în AIS-OS: o schimbare se face întâi acolo, apoi se copiază | Claude, pentru copii | copiile lipsă: procesul spec → plan, care e dovada de AI coding, n-ar fi vizibil în repo |
| D31 | **Android:** `minSdk` 26, adică Android 8. HTTP necriptat permis, fiindcă adresa serverului se schimbă. Permisiunea de notificări se cere la rulare pe Android 13+ | Claude | `minSdk` mai mic, care ar cere cod separat pentru canalele de notificare; o listă fixă de adrese permise pentru HTTP, imposibilă cu IP-ul de acasă care se schimbă |
| D32 | **Pachetele serverului:** câte unul pe entitate principală. Entitățile-copil stau la părinte: `ChatMessage` în `conversation`, `Question` în `quiz`, `AttemptAnswer` în `attempt`, `AuthToken` în `auth` | Claude | câte un pachet pe fiecare dintre cele 12 tabele, cu pachete de o singură clasă |
| D33 | **`pkg` se șterge când apare `course`,** primul CRUD adevărat, în faza 1 | Claude, neconfirmat | `pkg` păstrat ca exemplu, care încurcă la prezentare |
| D34 | **Ollama se instalează la faza 4, nu la faza 0.** Până acolo merge „AI-ul fals” | Claude, neconfirmat | Ollama din faza 0, instalat cu luni înainte de prima folosire |
| D35 | **`spring.jpa.open-in-view=false`.** DTO-urile se construiesc în service, în tranzacție | Claude | valoarea implicită, care ține conexiunea la bază deschisă până la răspuns și scoate un avertisment la pornire |
| D36 | **AI-ul fals și cel real stau unul lângă altul,** iar configurația îl alege: `app.ai.provider=fake` sau `ollama` (§6.5) | Claude | AI-ul fals șters la faza 4, care pierde varianta de test fără Ollama |
| D37 | **Query-urile custom se scriu în JPQL, nu în SQL nativ,** ca să ruleze la fel pe MySQL și pe H2 | Claude | SQL nativ, care pe H2 poate da alt rezultat |
| D38 | **Câmpul „Adresa serverului” de pe Android** se completează la login și se ține minte | design | adresa scrisă în cod, care s-ar schimba între acasă și prezentare |
| D39 | **Relațiile sînt doar `@ManyToOne`, de la copil la părinte, cu `@OnDelete(CASCADE)`.** Ștergerea în cascadă o face MySQL, deci ordinea dintre `attempt_answers` și `questions` nu mai depinde de cod (§4.3). Adăugată pe 20 oct., la planul fazei 1 | Claude | cascada din JPA pe `@OneToMany`, care cere colecții încărcate și ordine atentă |
| D40 | **Lucrul din fundal îl pornește controller-ul,** după ce service-ul a salvat rândul (§6.3). La notare, încercarea se salvează cu `TransactionTemplate`, iar notificarea pleacă după commit. Adăugată pe 20 oct. | Claude | `@TransactionalEventListener`, un mecanism în plus de explicat |
| D41 | **Textul extras, rezumatul și mesajele de chat sînt `@Lob`,** adică `longtext` în MySQL, nu TEXT, ca în §4.1. Același tip pe MySQL și pe H2, fără limita de 64 KB. Adăugată pe 20 oct. | Claude | TEXT, care pe H2 se comportă altfel și se oprește la 64 KB |
| D42 | **Constructorii pentru injecție se scriu de mână,** ca dependențele să se vadă (D12). Lombok rămâne doar pe entități. Adăugată pe 20 oct. | Claude | `@RequiredArgsConstructor`, care ascunde constructorul |
| D43 | **O singură excepție pentru erori, `ApiException`,** cu statusul și mesajul (§5.1). Adăugată pe 20 oct. | Claude | câte o clasă de excepție pentru fiecare cod |
| D44 | **Utilizatorul curent ajunge în controller ca `@RequestAttribute`,** pus de `AuthInterceptor`. Adăugată pe 20 oct. | Claude | un obiect ținut pe fir (`ThreadLocal`), greu de urmărit |
| D45 | **AI-ul fals simulează un eșec când textul conține `EROARE-AI`,** ca stările `FAILED` să se verifice fără Ollama. Întârzierea lui e `app.ai.fake-delay-ms=1500`. Adăugată pe 20 oct. | Claude | eșecurile verificabile abia la faza 4 |
| D46 | **Worker-ul de chat primește id-ul mesajului întrebat;** istoricul sînt cele 10 mesaje dinaintea lui. Două întrebări trimise repede primesc fiecare răspunsul ei. Adăugată pe 20 oct. | Claude | „ultimul mesaj din conversație”, care la două întrebări rapide ar răspunde de două ori la a doua |
| D47 | **Colecția Postman stă în `docs\postman\`,** în format v2.1. Cererile WebSocket nu intră în export și se fac de mână. Adăugată pe 20 oct. | Claude | — |
| D48 | **Versiunile web-ului sînt exacte:** Vue 3.5.44, Vuetify 4.2.6, Vite 8.3.4, vue-router 5.4.0, Axios 1.20.0, @vitejs/plugin-vue 6.0.10, vite-plugin-vuetify 2.1.3, @mdi/font 7.4.47. Adăugată pe 20 oct., la planul fazei 2 | Claude | Vuetify 4.3.0, ieșit cu o zi înainte de plan |
| D49 | **Vite pornește pe 5173 cu `strictPort`.** Un port ocupat oprește pornirea. Adăugată pe 20 oct. | Claude | mutarea tăcută pe 5174, unde CORS ar bloca web-ul fără un mesaj clar |
| D50 | **WebSocket-ul web-ului se reconectează la 3 secunde și se oprește după 5 eșecuri la rând.** Orice 401 de la REST închide sesiunea și conexiunea. Adăugată pe 20 oct. | Claude | reconectarea la nesfârșit, care cu un token expirat ar bate serverul la 3 secunde |
| D51 | **Orele trimise serverului sînt ora locală, fără fus orar,** de exemplu `2026-11-05T14:32:10`, fiindcă serverul lucrează cu `LocalDateTime`. Adăugată pe 20 oct. | Claude | `toISOString()`, care trimite ora UTC cu `Z` |
| D52 | **Componentele web primesc evenimentele printr-un singur `ws.js`,** cu `subscribe` și `publish`. Tot pe acolo trec evenimentele locale, ca `NOTIFICATIONS_CHANGED`. Adăugată pe 20 oct. | Claude | Pinia sau un magazin de stare, o bibliotecă în plus |
| D53 | **Componentele Vuetify se importă automat,** prin `vite-plugin-vuetify`, iar textele lui proprii sînt în română. Adăugată pe 20 oct. | Claude | înregistrarea de mână a fiecărei componente |
| D54 | **Proiectul Android se face cu wizard-ul Android Studio,** „Empty Views Activity”, Java, `minSdk` 26, pachetul `aistudyhub.android`. Fișierele de build rămân în Kotlin DSL, cum le pune wizard-ul; codul aplicației e doar Java. AGP, Gradle și SDK-ul sînt cele ale wizard-ului; Retrofit și converter-gson sînt fixate la 3.0.0. Adăugată pe 20 oct., la planul fazei 3 | Claude | proiectul scris de mână, fără wrapper-ul Gradle generat |
| D55 | **Listele Android sînt `ListView` cu `ArrayAdapter`.** Adăugată pe 20 oct. | Claude | `RecyclerView`, cu adapter, ViewHolder și LayoutManager de explicat pentru liste mici |
| D56 | **`LiveSocket` stă în clasa `App`,** deschis după login și închis la logout. Se reconectează ca pe web (D50). Adăugată pe 20 oct. | Claude | WebSocket-ul ținut de un ecran, care s-ar închide la fiecare trecere între ecrane |
| D57 | **Datele calendaristice din DTO-urile Android sînt `String`,** formatate în `Dates`. Adăugată pe 20 oct. | Claude | un adaptor Gson pentru `LocalDateTime` |
| D58 | **Logica quiz-ului de pe telefon stă în `QuizSession`,** testată cu JUnit. `QuizActivity` nu se recreează la rotire. Adăugată pe 20 oct. | Claude | starea ținută în ecran, pierdută la rotire |
| D59 | **Adresa serverului se normalizează în `ServerAddress`:** portul 8083 e implicit, iar `http://`, `/api` și `/` de la final se acceptă. Adăugată pe 20 oct. | Claude | adresa folosită exact cum e scrisă, care pică la prima greșeală de tastare |
| D60 | **Telefonul arată notificare de sistem doar pentru evenimentele salvate.** `CHAT_REPLY` nu, fiindcă pe telefon nu există chat. Adăugată pe 20 oct. | Claude | — |
| D61 | **Răspunsurile Retrofit trec printr-o singură clasă, `ApiCallback`.** Un 401 golește sesiunea și duce la login. Adăugată pe 20 oct. | Claude | tratarea erorilor repetată în fiecare ecran |
| D62 | **Candidatul de ~4B e `gemma3:4b`,** din aceeași familie cu `gemma3:1b`. Rezerva e `qwen3:4b`, cu `think: false`, doar dacă `gemma3:4b` nu trece pragurile. Adăugată pe 20 oct., la planul fazei 4 | Claude | `qwen3:4b` din prima: un model care „gândește” înainte să răspundă, deci mai lent pe procesor |
| D63 | **Pragurile de alegere a modelului:** quiz-ul de 5 întrebări e valid din prima în cel puțin 4 din 5 încercări; quiz-ul vine în cel mult 90 s, rezumatul în cel mult 60 s. Dintre modelele care trec, câștigă cel cu rezumatele mai bune, după nota lui Tudor. Dacă niciunul nu trece pragul de timp, se reia cu `max-chars` 8000. Adăugată pe 20 oct. | Claude | alegerea după impresie, fără cifre |
| D64 | **Măsurarea trece prin codul real,** într-un test care rulează doar cu `-Dbenchmark=true`. Rezultatele intră în `docs\masurare-ai.md`. Adăugată pe 20 oct. | Claude | măsurarea cu `curl` direct în Ollama, care ocolește prompturile, limita și validatorul nostru |
| D65 | **`RestClient`-ul pentru Ollama e un bean propriu, în `AiConfig`,** construit cu `RestClient.builder()`, cu 5 s pentru conectare și `timeout-seconds` pentru citire. Adăugată pe 20 oct. | Claude | un starter nou doar pentru `RestClient.Builder` |
| D66 | **`num_ctx` se alege din măsurare:** cel mai mic dintre 4096, 8192 și 16384 care încape cel mai mare `prompt_eval_count`, plus 2048 pentru răspuns. Când promptul umple contextul, serverul scrie un avertisment în log. Adăugată pe 20 oct. | Claude | o valoare fixă, aleasă din ochi |
| D67 | **Prompturile cer răspunsul în limba documentului.** E propunerea lui Claude, confirmată sau schimbată de Tudor la măsurare. Adăugată pe 20 oct. | Claude | mereu în română, care pe PDF-uri în engleză amestecă limbile |
| D68 | **După faza 4, `app.ai.provider=ollama` e implicit.** AI-ul fals rămâne pentru lucrul fără Ollama și pentru teste. Adăugată pe 20 oct. | Claude | — |
| D69 | **Use-case-ul îl scrie Claude ca fișier draw.io;** Tudor îl aranjează și îl exportă în SVG din `app.diagrams.net`. Adăugată pe 20 oct., la planul fazei 5 | Claude | draw.io instalat pe laptop |
| D70 | **Schema bazei se exportă cu `mysqldump --no-data`,** iar diagrama bazei se face din ea, nu din spec. Adăugată pe 20 oct. | Claude | diagrama scrisă din memorie, care se poate abate de la baza reală |
| D71 | **Ghidul de prezentare are cel puțin 20 de întrebări probabile,** fiecare cu fișierul care susține răspunsul. Adăugată pe 20 oct. | Claude | — |
| D72 | **Ținta pentru demo e sub 5 minute,** de ajustat când se află timpul fiecărei echipe. Adăugată pe 20 oct. | Claude | — |
| D73 | **O repetiție trece** dacă demo-ul merge fără blocaj în timpul țintă, dacă din 10 întrebări alese la întâmplare cel puțin 8 primesc răspuns complet sau parțial, și dacă nicio întrebare despre arhitectură, drumul cererii, WebSocket și AI nu rămâne fără răspuns. Adăugată pe 20 oct. | Claude | „ne simțim pregătiți”, fără criteriu |

---

## 3 · Arhitectura

**Pe înțeles.** Totul trece prin server. Browserul și telefonul nu vorbesc
niciodată direct cu baza sau cu AI-ul.

**Analogia.** E un ghișeu. Clientul vorbește doar cu funcționarul. Funcționarul
merge la arhivă (MySQL), la dulapul cu dosare (`uploads\`) și la expert (Ollama),
apoi îl sună pe client când e gata (WebSocket).

**Cât de greu e de explicat:** ușor.

```
 Browser (Vue, :5173) ──REST/JSON──┐
                       ◄─WebSocket─┤
                                   ├──► Server Spring Boot (:8083) ──JPA──► MySQL (:3306, bazadate)
 Telefon (Android) ────REST/JSON───┤        │            │
                       ◄─WebSocket─┘        │            └──HTTP──► Ollama (:11434), din faza 4
                                            └──fișiere──► server\uploads\*.pdf
```

**Piesele:**

| Piesa | Ce face | De ce depinde |
|---|---|---|
| Serverul | API-ul REST, autentificarea, lucrul în fundal, notificările pe WebSocket, vorbitul cu AI-ul | MySQL, `uploads\`, Ollama |
| Web-ul | cele 8 pagini (§7) | serverul |
| Android | cele 3 operații (§8) | serverul, prin rețea locală |
| MySQL | cele 12 tabele, create de Hibernate | — |
| Ollama | modelul local, apelat doar din `OllamaClient` | — |

**Structura repo-ului:**

```
SCD-Proiect\                 un singur repo git, privat pe GitHub: AIStudyHub
├── server\                  Spring Boot 4.1.1, Java 21, Maven (mvnw), IntelliJ
│   └── uploads\             PDF-urile, în afara git-ului
├── web\                     Vue 3, Vuetify, Vite, Node 24
├── android\                 Java, XML, Gradle (gradlew), Android Studio
└── docs\                    diagrame, Postman, ghiduri, jurnal, copii ale spec-ului (§13)
```

**`.gitignore`, la rădăcină:**

- `server\target\`, `server\uploads\`, `server\application-local.properties`;
- `web\node_modules\`, `web\dist\`;
- `android\build\`, `android\app\build\`, `android\local.properties`,
  `android\.gradle\`;
- `.idea\` și fișierele IDE-urilor.

**Pachetele serverului,** sub `aistudyhub.server`, după D32:

| Pachet | Ce ține |
|---|---|
| `auth` | `AuthController`, `AuthService`, `AuthToken`, `AuthInterceptor`, `TokenService` |
| `user` | `User`, `UserRepository` |
| `course` | `Course` cu Controller, Service, Repository |
| `document` | `Document`, plus extragerea textului din PDF |
| `summary` | `Summary` |
| `conversation` | `Conversation`, `ChatMessage` |
| `quiz` | `Quiz`, `Question`, validarea quiz-ului primit de la AI |
| `attempt` | `QuizAttempt`, `AttemptAnswer`, notarea |
| `notification` | `Notification`, `NotificationService` |
| `progress` | cele două query-uri custom și endpoint-urile lor |
| `ai` | `AiClient`, `FakeAiClient`, `OllamaClient`, limita de text |
| `websocket` | handler-ul, harta de conexiuni, verificarea token-ului la conectare |
| `config` | CORS, interceptorul, firele pentru `@Async`, WebSocket-ul |
| `common` | clasa de erori și forma JSON a erorii |

---

## 4 · Baza de date

**Pe înțeles.** Douăsprezece tabele, legate ca un arbore. Fiecare utilizator
are cursurile lui, cursurile au documente, documentele au rezumate, conversații
și quiz-uri.

**Analogia.** E un dulap cu sertare. Sertarul mare e utilizatorul. În el stau
dosarele cursurilor, iar în fiecare dosar, PDF-urile cu fișele, discuțiile și
extemporalele lor. Când arunci un dosar, arunci tot ce e în el.

**Cât de greu e de explicat:** ușor pentru tabele, mediu pentru ștergerea în
cascadă.

### 4.1 · Tabelele

Toate au `id BIGINT` ca cheie primară, generat automat. Coloanele de stare și de
tip se salvează ca text (`@Enumerated(STRING)`). Fiecare tabel are cel puțin 4
coloane în afară de `id`.

| Tabel | Coloane | Note |
|---|---|---|
| `users` | `email` (unic, ≤255), `password_hash` (60), `display_name` (≤50), `created_at` | emailul se salvează fără spații și cu litere mici |
| `auth_tokens` | `token` (unic, 43), `user_id`, `created_at`, `expires_at` | un rând pe dispozitiv logat |
| `courses` | `user_id`, `name` (≤100), `description` (≤500, opțional), `created_at` | |
| `documents` | `course_id`, `title` (≤200), `original_filename`, `stored_path`, `status`, `page_count`, `extracted_text` (LONGTEXT), `error_message` (≤500), `uploaded_at` | `status` pornește din `PROCESSING` |
| `summaries` | `document_id`, `content` (TEXT), `model_name`, `status`, `created_at` | `content` e gol cât timp nu e `READY` |
| `conversations` | `user_id`, `document_id`, `title` (≤100), `created_at` | |
| `chat_messages` | `conversation_id`, `role` (`USER` sau `AI`), `content` (TEXT), `created_at` | |
| `quizzes` | `document_id`, `title` (≤200), `status`, `created_at` | întrebările apar abia la `READY` |
| `questions` | `quiz_id`, `text`, `option_a`, `option_b`, `option_c`, `option_d`, `correct_option` (A–D), `explanation` | exact 4 variante; normalizarea în tabel separat e respinsă, cu răspunsul pregătit pentru prezentare |
| `quiz_attempts` | `quiz_id`, `user_id`, `score`, `total_questions`, `started_at`, `finished_at` | |
| `attempt_answers` | `attempt_id`, `question_id`, `chosen_option`, `correct`, `answered_at` | `answered_at` are rost pe telefon, unde întrebările vin câte una |
| `notifications` | `user_id`, `type`, `message` (≤500), `is_read`, `created_at` | `is_read`, nu `read` (D27) |

`status` are trei valori: `PROCESSING`, `READY` și `FAILED`. Le folosesc
documentele, rezumatele și quiz-urile.

Numele tabelelor se scriu cu `@Table(name = "...")`. Fără el, Hibernate ar crea
tabele la singular.

### 4.2 · Relațiile

- `users` are mai multe `auth_tokens`, `courses`, `conversations`,
  `quiz_attempts` și `notifications`.
- `courses` are mai multe `documents`.
- `documents` are mai multe `summaries`, `quizzes` și `conversations`.
- `conversations` are mai multe `chat_messages`.
- `quizzes` are mai multe `questions` și `quiz_attempts`.
- `quiz_attempts` are mai multe `attempt_answers`, iar fiecare răspuns indică o
  întrebare.

**Tabelele le creează Hibernate,** cu `ddl-auto=update`. Schema rezultată se
exportă în `docs\schema.sql` și din ea se face diagrama bazei.

### 4.3 · Ștergerea în cascadă

Ștergerea unui curs ia cu el documentele. Ștergerea unui document ia rezumatele,
conversațiile cu mesajele lor și quiz-urile cu întrebările, încercările și
răspunsurile lor. Ia și fișierele PDF de pe disc. În interfață, fiecare ștergere
cere confirmare.

**Atenție la ordine:** `attempt_answers` indică și spre `questions`. Răspunsurile
trebuie șterse înaintea întrebărilor, altfel MySQL refuză ștergerea quiz-ului.
Mecanismul e alegerea planului: cascadă în baza de date (`@OnDelete`) sau ordine
explicită în service. Un test trebuie să arate că ștergerea unui quiz cu
încercări merge.

Notificările nu se șterg odată cu documentul. Sînt doar text.

### 4.4 · Consistența

Profesorul cere ca aplicația să meargă fără editări manuale în bază. Pentru
fiecare tabel, ce îl creează și ce îl schimbă din aplicație:

| Tabel | Se creează din | Se schimbă sau se șterge din |
|---|---|---|
| `users` | cont nou | — (D10 a tăiat `/users/me`) |
| `auth_tokens` | login | logout, expirare |
| `courses` | `POST /courses` | `PUT`, `DELETE /courses/{id}` |
| `documents` | upload | lucrul în fundal (stare), `DELETE /documents/{id}`, ștergerea cursului |
| `summaries` | `POST /documents/{id}/summaries` | lucrul în fundal; ștergerea documentului |
| `conversations` | `POST /documents/{id}/conversations` | `DELETE /conversations/{id}` |
| `chat_messages` | `POST /conversations/{id}/messages` și răspunsul AI | ștergerea conversației |
| `quizzes`, `questions` | `POST /documents/{id}/quizzes` și lucrul în fundal | `DELETE /quizzes/{id}` |
| `quiz_attempts`, `attempt_answers` | `POST /quizzes/{id}/attempts` | ștergerea quiz-ului |
| `notifications` | evenimentele din §6.4 | `PUT /notifications/{id}/read` |

Starea `PROCESSING` rămasă după o oprire a serverului e singurul loc în care ar
fi apărut o inconsistență. O rezolvă D25.

---

## 5 · API-ul

**Pe înțeles.** 28 de uși în server, fiecare cu adresa și cu metoda ei: GET
citește, POST creează, PUT schimbă, DELETE șterge.

**Analogia.** E meniul unui restaurant. Fiecare fel are un nume (URL-ul) și un fel
de comandă (metoda). Bucătăria (service-ul) nu se vede din sală.

**Cât de greu e de explicat:** ușor pentru CRUD. Mediu pentru cele 7 complexe,
fiindcă patru dintre ele răspund imediat și termină treaba în fundal.

### 5.1 · Reguli comune

- **Totul stă sub `/api`.** Corpul e JSON, cu excepția upload-ului, care e
  `multipart/form-data`.
- **Token-ul vine în header:** `Authorization: Bearer <token>`. Fără token, cu
  unul greșit sau cu unul expirat, răspunsul e 401. Fac excepție
  `/api/auth/register` și `/api/auth/login`.
- **Fiecare utilizator vede doar datele lui.** Resursa altcuiva răspunde cu 404
  (D26).
- **Erorile au o singură formă,** `{ "status": 404, "message": "Cursul nu
  există" }`, cu mesajul în română:

  | Cod | Când |
  |---|---|
  | 400 | date invalide; mesajul spune care câmp |
  | 401 | fără token, token greșit sau expirat, parolă greșită |
  | 404 | resursa nu există sau e a altcuiva |
  | 409 | conflict de stare: documentul nu e `READY`, quiz-ul nu e `READY`, emailul e deja folosit |
  | 413 | fișierul are peste 20 MB |
  | 500 | eroare neașteptată, cu mesaj generic; detaliile stau în log |

  409 e adăugat de Claude la lista din design.
- **Lucrul în fundal răspunde cu 202** și cu rândul nou în starea `PROCESSING`.
  Rezultatul vine pe WebSocket (§6.4).
- **Căutarea (`search`)** caută textul oriunde în nume sau în titlu, fără să țină
  cont de litere mari sau mici. Filtrele lipsă se ignoră, iar cele prezente se
  combină cu ȘI. Listele vin cu cele mai noi întâi, în afară de cursuri, care
  vin după nume.
- **Datele calendaristice** circulă în format ISO 8601.

### 5.2 · Cele 18 CRUD

| # | Endpoint | Ce face | Răspuns |
|---|---|---|---|
| 1 | `GET /courses?search=` | cursurile mele | `[Course]` |
| 2 | `POST /courses` | curs nou: `name` (1–100), `description` (≤500, opțional) | 201 `Course` |
| 3 | `PUT /courses/{id}` | schimbă numele și descrierea | `Course` |
| 4 | `DELETE /courses/{id}` | șterge cursul cu tot ce e în el (§4.3) | 204 |
| 5 | `GET /documents?courseId=&status=&search=` | documentele mele, fără textul extras | `[Document]` |
| 6 | `GET /documents/{id}` | un document, cu lungimea textului și cât din el vede AI-ul | `DocumentDetail` |
| 7 | `DELETE /documents/{id}` | șterge documentul și fișierul | 204 |
| 8 | `GET /documents/{id}/summaries` | istoricul rezumatelor, inclusiv cele eșuate (D24) | `[Summary]` |
| 9 | `POST /documents/{id}/conversations` | conversație nouă: `title` opțional, implicit „Conversație din 20.10, 14:30”. Documentul trebuie să fie `READY`, altfel 409 | 201 `Conversation` |
| 10 | `GET /conversations?documentId=` | conversațiile mele | `[Conversation]` |
| 11 | `GET /conversations/{id}` | o conversație, cu toate mesajele | `ConversationDetail` |
| 12 | `DELETE /conversations/{id}` | șterge conversația | 204 |
| 13 | `GET /quizzes?courseId=&documentId=&search=` | quiz-urile mele | `[Quiz]` |
| 14 | `GET /quizzes/{id}` | quiz-ul cu întrebările, **fără răspunsul corect și fără explicație** (D17) | `QuizDetail` |
| 15 | `DELETE /quizzes/{id}` | șterge quiz-ul cu întrebările și încercările | 204 |
| 16 | `GET /attempts?quizId=` | încercările mele; fără `quizId`, tot istoricul | `[Attempt]` |
| 17 | `GET /notifications?unread=` | ultimele 50 de notificări; cu `unread=true`, doar cele necitite | `[Notification]` |
| 18 | `PUT /notifications/{id}/read` | marchează notificarea ca citită | 204 |

**Ce conțin DTO-urile principale:**

- `Course`: `id`, `name`, `description`, `createdAt`.
- `Document`: `id`, `courseId`, `courseName`, `title`, `originalFilename`,
  `status`, `pageCount`, `errorMessage`, `uploadedAt`.
- `DocumentDetail`: tot ce are `Document`, plus `textLength`, adică câte
  caractere s-au extras, și `aiChars`, adică câte vede AI-ul, cel mult limita.
- `Summary`: `id`, `content`, `modelName`, `status`, `createdAt`.
- `Conversation`: `id`, `documentId`, `documentTitle`, `title`, `createdAt`.
  `ConversationDetail` adaugă `messages`, fiecare cu `id`, `role`, `content` și
  `createdAt`.
- `Quiz`: `id`, `documentId`, `documentTitle`, `courseId`, `courseName`, `title`,
  `status`, `questionCount`, `createdAt`.
- `QuizDetail`: tot ce are `Quiz`, plus `questions`, fiecare cu `id`, `text` și
  variantele `a`–`d`.
- `Attempt`: `id`, `quizId`, `quizTitle`, `score`, `totalQuestions`,
  `startedAt`, `finishedAt`.
- `Notification`: `id`, `type`, `message`, `read`, `createdAt`.

### 5.3 · Cele 3 de cont, nenumărate la CRUD

- **`POST /auth/register`** primește `email`, `password` și `displayName`.
  - Parola are între 8 și 72 de caractere. 72 de octeți e limita BCrypt.
  - `displayName` are între 1 și 50 de caractere.
  - Emailul folosit deja primește 409.
  - Răspunde cu 201 și utilizatorul, fără token. Web-ul face login imediat după.
- **`POST /auth/login`** primește `email` și `password`.
  - Răspunde cu `token`, `displayName` și `expiresAt`.
  - Datele greșite primesc 401, cu „Email sau parolă greșită”, fără să spună care
    dintre ele.
- **`POST /auth/logout`** șterge token-ul cu care a venit cererea și răspunde cu
  204.

### 5.4 · Cele 7 complexe

**1. `POST /courses/{id}/documents`: upload cu procesare în fundal.**

- **Intră:** `file` (PDF) și `title`, opțional. Titlul implicit e numele
  fișierului fără `.pdf`.
- **Verificări:** fișierul trebuie să înceapă cu `%PDF-`, altfel 400. Peste 20 MB,
  413.
- **Imediat:** fișierul se salvează ca `uploads\<uuid>.pdf`, se creează rândul
  `PROCESSING` și se răspunde cu 202 și `Document`.
- **În fundal:**
  - PDFBox extrage textul și numără paginile;
  - sub 100 de caractere de text în tot documentul înseamnă `FAILED`, cu „PDF-ul
    pare scanat”;
  - un PDF stricat sau cu parolă înseamnă `FAILED`, cu mesajul potrivit;
  - altfel, `READY`.
- **Notificarea:** `DOCUMENT_READY` sau `DOCUMENT_FAILED`.

**2. `POST /documents/{id}/summaries`: rezumat cu AI.**

- Documentul trebuie să fie `READY`, altfel 409.
- **Imediat:** rândul `PROCESSING` și 202.
- **În fundal:** `AiClient.summarize` primește textul tăiat la limită (§6.5).
  Apoi rezumatul trece pe `READY`, cu `content` și `model_name`, sau pe `FAILED`.
- **Notificarea:** `SUMMARY_READY` sau `SUMMARY_FAILED`.
- Un rezumat nou nu-l șterge pe cel vechi. Toate rămân în istoric.

**3. `POST /conversations/{id}/messages`: o întrebare în chat.**

- **Intră:** `content`, între 1 și 2.000 de caractere.
- **Imediat:** mesajul utilizatorului se salvează cu `role=USER` și se răspunde cu
  202 și mesajul salvat.
- **În fundal:** `AiClient.answer` primește textul documentului tăiat la limită,
  ultimele 10 mesaje din conversație (D23) și întrebarea. Răspunsul se salvează
  cu `role=AI`.
- **Pe WebSocket:** `CHAT_REPLY`, cu mesajul AI. La eșec, `CHAT_FAILED`.
  Mesajul utilizatorului rămâne, iar interfața arată „AI-ul n-a răspuns, scrie
  din nou”.

**4. `POST /documents/{id}/quizzes`: quiz generat de AI.**

- **Intră:** `questionCount`, între 3 și 10, implicit 5 (D16), și `title`,
  opțional. Titlul implicit e „Quiz: <titlul documentului>”.
- Documentul trebuie să fie `READY`, altfel 409.
- **Imediat:** quiz-ul `PROCESSING`, fără întrebări, și 202.
- **În fundal:**
  1. `AiClient.generateQuiz` cere exact `questionCount` întrebări.
  2. Rezultatul trece prin `QuizValidator` (§6.5).
  3. Dacă e invalid, se reîncearcă o singură dată.
  4. Dacă e tot invalid, quiz-ul trece pe `FAILED`.
  5. Dacă e valid, întrebările și starea `READY` se salvează **într-o singură
     tranzacție**.
- **Notificarea:** `QUIZ_READY` sau `QUIZ_FAILED`.

**5. `POST /quizzes/{id}/attempts`: notarea unei încercări.**

- **Intră:** `startedAt` și `answers`, fiecare cu `questionId`, `chosenOption`
  (A–D) și `answeredAt`.
- **Reguli:**
  - quiz-ul trebuie să fie `READY`, altfel 409;
  - fiecare întrebare a quiz-ului primește exact un răspuns, altfel 400;
  - un `answeredAt` lipsă sau din viitor devine ora serverului.
- **Notarea:** `score` e numărul răspunsurilor corecte, iar `total_questions` e
  numărul întrebărilor. `finished_at` e ora serverului. Încercarea și răspunsurile
  se salvează într-o singură tranzacție.
- **Răspunde** cu 201 și rezultatul: `attemptId`, `score`, `totalQuestions` și,
  pentru fiecare întrebare, `text`, `chosenOption`, `correctOption`, `correct` și
  `explanation`. Abia aici apare baremul (D17).
- **Notificarea:** `ATTEMPT_GRADED`, de exemplu „Quiz: Curs 3, 4 din 5”. Ea face
  ca scorul dat pe telefon să apară live pe web.
- Același quiz se poate rezolva de câte ori vrei. Fiecare încercare e un rând nou.

**6. `GET /progress/courses`: media pe curs, query custom.**

- Pentru fiecare curs al meu întoarce `courseId`, `courseName`, `attemptCount` și
  `averagePercent`. `averagePercent` e media lui `score * 100 / total_questions`,
  cu o zecimală, și e gol când n-am nicio încercare.
- **Query-ul:** JPQL cu JOIN de la `courses` la `documents`, `quizzes` și
  `quiz_attempts`, cu GROUP BY pe curs. JOIN-urile sînt LEFT, ca să apară și
  cursurile fără încercări.

**7. `GET /progress/weak-questions?limit=`: întrebările greșite cel mai des,
query custom.**

- `limit` e între 1 și 50, implicit 10.
- Pentru fiecare întrebare greșită măcar o dată întoarce `questionId`,
  `questionText`, `quizId`, `quizTitle`, `timesAnswered` și `timesWrong`.
  Ordinea e după `timesWrong`, descrescător.
- **Query-ul:** JPQL pe `attempt_answers`, `questions`, `quizzes` și
  `quiz_attempts`, filtrat pe utilizator, cu GROUP BY pe întrebare și HAVING pe
  greșeli.

### 5.5 · Rezerve și tăieri

- **Rezervă:** `GET /progress/history`, tot cu query custom. Rezervă sînt și
  filtrele de pe liste, scrise cu `@Query`. Intră doar dacă profesorul nu
  socotește clar custom cele două query-uri de mai sus.
- **Dacă după faza 1 tot sînt prea multe endpoint-uri,** se taie `GET
  /documents/{id}`, cele două `DELETE` de la conversații și quiz-uri, și logout.
  Ajung 24, tot peste minime.
- **Tăiate intenționat, de nu readăugat:**
  - `GET /courses/{id}`: pagina cursului ia numele din lista de cursuri;
  - `PUT /documents/{id}`, `GET /attempts/{id}`, `PUT /questions/{id}`,
    `DELETE /questions/{id}`;
  - `GET /search`, `GET /documents/{id}/file`;
  - `PUT /notifications/read-all`, `DELETE /notifications/{id}`,
    `DELETE /summaries/{id}`;
  - `GET`/`PUT`/`DELETE /users/me`;
  - `PUT /conversations/{id}`, `PUT /quizzes/{id}`.

**Postman:** colecția stă în `docs\postman\`, cu fiecare endpoint marcat CRUD,
complex sau custom. Token-ul e variabilă de colecție, completată automat de
cererea de login.

---

## 6 · Interiorul serverului

### 6.1 · Drumul unei cereri

**Pe înțeles.** Fiecare cerere trece prin aceleași patru camere, mereu în
aceeași ordine. **Analogia:** ghișeul. Portarul verifică legitimația, funcționarul
primește cererea, șeful de birou aplică regulile, arhivarul scoate dosarul.
**Cât de greu:** ușor.

`AuthInterceptor` → `Controller` → `Service` → `Repository` → MySQL.

- **Controller-ul** primește cererea și DTO-ul validat cu `@Valid`, cheamă
  service-ul și întoarce DTO-ul. Logică nu are.
- **Service-ul** ține regulile și tranzacțiile. Tot el construiește DTO-urile,
  fiindcă `open-in-view` e oprit (D35).
- **Repository-ul** e o interfață Spring Data JPA, cu metode derivate din nume
  sau cu `@Query`.
- **Erorile** se aruncă din service și se transformă în JSON într-un singur
  `@RestControllerAdvice` (§5.1).

**DTO-ul, pe înțeles:** e fișa dată clientului, nu dosarul intern. Clientul nu
vede niciodată hash-ul parolei, și nu apar bucle.

### 6.2 · Autentificarea

**Pe înțeles.** **Analogia:** brățara de la festival. La intrare arăți biletul
(login) și primești o brățară cu cod (token). La fiecare scenă arăți brățara
(header-ul). La plecare ți-o tai (logout). **Cât de greu:** mediu. E tiparul 3
din cele cinci.

- **Parola** se salvează ca hash BCrypt, prin `BCryptPasswordEncoder` din
  `spring-security-crypto`. Din Spring Security se folosește doar biblioteca asta,
  nu tot framework-ul.
- **Token-ul** are 32 de octeți din `SecureRandom`, scriși în Base64 URL, adică 43
  de caractere. Se salvează în `auth_tokens`, cu `expires_at` peste 7 zile (D22).
- **`AuthInterceptor`** se înregistrează pe `/api/**`, fără `/api/auth/register`
  și `/api/auth/login`.
  - Citește header-ul și caută token-ul.
  - Dacă nu-l găsește sau e expirat, răspunde cu 401. Pe cel expirat îl și
    șterge.
  - Altfel pune `userId` în cerere, de unde îl iau controller-ele.
  - Cererile `OPTIONS` trec fără verificare. Altfel, browserul cade la
    pre-verificarea CORS.
- **Logout-ul** șterge doar token-ul curent. Celelalte dispozitive rămân logate.

### 6.3 · Lucrul în fundal

**Pe înțeles.** O cerere care durează mult nu ține clientul la ghișeu. Primește
un bon și e anunțat când e gata. **Analogia:** chelnerul ia comanda și pleacă la
altă masă, iar bucătarul gătește. E ca `ServerMultifir` din laborator, care
pornea câte un `TratareClient` pe fir. **Cât de greu:** greu. E tiparul 2, cel mai
important de înțeles.

- **`@EnableAsync`,** cu un `ThreadPoolTaskExecutor` de exact 2 fire. Coada e
  nelimitată. Supraîncărcarea nu se tratează, fiindcă e un singur utilizator
  real.
- **Patru operații rulează în fundal:** extragerea textului, rezumatul, răspunsul
  din chat și quiz-ul.
- **Tiparul e același la toate patru:**
  1. endpoint-ul salvează rândul `PROCESSING` și răspunde cu 202;
  2. metoda `@Async` primește doar `id`-ul;
  3. citește rândul din nou, face treaba și salvează rezultatul;
  4. trimite notificarea.
- **Metoda `@Async` stă în altă clasă decât cea care o cheamă.** Altfel Spring o
  rulează pe același fir, fără niciun avertisment.
- **Lucrul din fundal pornește abia după ce rândul `PROCESSING` e salvat de-a
  binelea (commit).** Dacă pornește din interiorul tranzacției, firul din fundal
  poate căuta rândul înainte să existe, iar rândul rămâne `PROCESSING` pentru
  totdeauna. Mecanismul îl alege planul, de exemplu apelul din controller după ce
  service-ul a terminat sau un eveniment ascultat după commit.
- **Dacă rândul a fost șters între timp,** de exemplu documentul, lucrul din
  fundal se oprește fără eroare.
- **La pornirea serverului** (D25), un `ApplicationRunner` trece pe `FAILED` tot
  ce a rămas `PROCESSING` la documente, rezumate și quiz-uri. Documentele
  primesc mesajul „Serverul s-a oprit în timpul procesării”.

### 6.4 · WebSocket-ul și notificările

**Pe înțeles.** Serverul are nevoie de un fel să-l anunțe pe client fără să fie
întrebat. **Analogia:** apelul telefonic față de scrisoare. REST e scrisoarea,
cu întrebare și răspuns. WebSocket-ul e linia ținută deschisă, pe care serverul
poate vorbi oricând. E un socket deschis, ca `ServerSimplu` din laborator, doar
că pornește ca HTTP. **Cât de greu:** mediu. E mecanismul de server activ cerut de
profesor.

- **Adresa:** `ws://<server>:8083/ws?token=<token>`. Un handler simplu
  (`TextWebSocketHandler`), fără STOMP.
- **La conectare,** un `HandshakeInterceptor` verifică token-ul ca
  `AuthInterceptor`. Un token greșit sau expirat refuză conexiunea.
- **Harta conexiunilor:** `userId → conexiuni`, ca web-ul și telefonul să fie
  conectate în același timp. Conexiunea închisă iese din hartă.
- **Trimiterea:** o conexiune nu suportă două trimiteri simultane, iar cele 2
  fire din fundal pot trimite deodată. Fiecare conexiune se învelește deci în
  `ConcurrentWebSocketSessionDecorator`.
- **Direcția:** doar server → client. Ce trimite clientul se ignoră.
- **`NotificationService.notify(userId, type, message, data)`** salvează
  notificarea în tabel, dacă tipul se salvează, și o trimite pe toate
  conexiunile utilizatorului.

**Forma unui mesaj:**

```json
{
  "type": "QUIZ_READY",
  "notificationId": 41,
  "message": "Quiz-ul „Quiz: Curs 3” e gata.",
  "data": { "documentId": 12, "quizId": 7 },
  "createdAt": "2026-11-05T14:32:10"
}
```

**Evenimentele:**

| `type` | Se salvează ca notificare | Când | `data` |
|---|---|---|---|
| `DOCUMENT_READY` | da | textul e extras | `documentId`, `courseId` |
| `DOCUMENT_FAILED` | da | PDF scanat, stricat sau eroare | `documentId`, `courseId` |
| `SUMMARY_READY` | da | rezumatul e gata | `documentId`, `summaryId` |
| `SUMMARY_FAILED` | da | AI-ul a eșuat | `documentId`, `summaryId` |
| `QUIZ_READY` | da | quiz-ul e salvat | `documentId`, `quizId` |
| `QUIZ_FAILED` | da | quiz invalid de două ori sau eroare AI | `documentId`, `quizId` |
| `ATTEMPT_GRADED` | da | încercarea e notată | `quizId`, `attemptId`, `score`, `total` |
| `CHAT_REPLY` | nu (D28) | AI-ul a răspuns în chat | `conversationId` și mesajul întreg |
| `CHAT_FAILED` | nu | AI-ul n-a răspuns | `conversationId` |

La `CHAT_REPLY` și `CHAT_FAILED`, `notificationId` e gol.

### 6.5 · AI-ul

**Pe înțeles.** Restul serverului nu știe ce AI e în spate. Cere doar un rezumat,
un răspuns sau un quiz. **Analogia:** o priză. Până la faza 4 e băgat în ea un
aparat de test (AI-ul fals), iar la faza 4 se bagă aparatul adevărat (Ollama).
Priza nu se schimbă. E un argument bun de prezentare. **Cât de greu:** mediu.
Partea grea e de ce limita de text și de ce fără RAG.

**Interfața:**

```java
public interface AiClient {
    String summarize(String documentText);
    String answer(String documentText, List<ChatTurn> history, String question);
    List<GeneratedQuestion> generateQuiz(String documentText, int questionCount);
    String modelName();
}
```

Erorile ies ca `AiException`: model oprit, timeout, JSON care nu se poate citi.
`ChatTurn` și `GeneratedQuestion` sînt `record`-uri din pachetul `ai`.

**Cele două implementări** (D36) stau sub `app.ai.provider`, cu
`@ConditionalOnProperty`:

- **`FakeAiClient`,** de la faza 1:
  - întoarce texte previzibile, marcate „[AI fals]”;
  - face quiz-uri din primele propoziții ale documentului, cu răspunsul corect
    rotit între A și D, ca notarea să fie testată pe toate variantele;
  - așteaptă puțin, configurabil, ca trecerea `PROCESSING` → `READY` să se vadă
    în interfață.
- **`OllamaClient`,** de la faza 4:
  - folosește `RestClient`, nu `WebClient`, fiindcă nu e nevoie de stack reactiv;
  - cheamă `POST http://localhost:11434/api/chat`, cu `stream: false`;
  - setează `options.num_ctx` explicit, fiindcă Ollama taie fără să anunțe ce
    depășește contextul;
  - la quiz trimite în `format` schema JSON a răspunsului. Documentația Ollama
    acceptă la `format` fie `"json"`, fie o schemă JSON, verificat pe 20
    octombrie;
  - prompturile stau tot în `OllamaClient`;
  - un timeout de citire, configurabil, implicit 180 de secunde, fiindcă laptopul
    n-are placă video.

**Limita de text** (D7):

- `TextLimiter` taie textul documentului la `app.ai.max-chars`: 8.000 de
  caractere, cam 4–5 pagini, ales de Tudor pe 10 noiembrie, după măsurare
  (`docs\masurare-ai.md` din repo).
- Tăietura se face la ultimul spațiu dinaintea limitei, nu în mijlocul unui
  cuvânt.
- Interfața arată „AI-ul a văzut primele X din Y caractere” când X < Y.
- `num_ctx` e 8.192 (D66): cel mai mare `prompt_eval_count` măsurat a fost
  2.764, plus 2.048 pentru răspuns, deci 4.096 nu ajunge.
- Textul trimis modelului e curățat înainte: spațiile multiple, rândurile goale în
  șir și liniile de tipul `____` se strâng. Fără asta, pe PDF-uri reale, `gemma3`
  copia rândurile goale până când Ollama oprea cererea („token repeat limit
  reached”).

**`QuizValidator`** verifică ce a venit de la AI:

- exact `questionCount` întrebări;
- fiecare cu text și cu 4 variante, toate nevide;
- răspunsul corect între A și D;
- o explicație nevidă.

Primul eșec, fie validare, fie `AiException`, duce la o reîncercare. Al doilea
duce la `FAILED` și `QUIZ_FAILED`.

**Hotărâte la faza 4, pe 10 noiembrie 2026** (`docs\masurare-ai.md` din repo):

- **modelul e `gemma3:4b`.** Niciun model nu trece pragurile de timp din D63 pe
  laptop, fără placă video, iar Tudor a ales calitatea: rezumat ~0,5–2,5 min, quiz
  ~1,5–2,5 min, toate cele 30 de quiz-uri valide din prima. `gemma3:1b` copia
  documentul în loc să-l rezume;
- limita de text e 8.000 de caractere, iar `num_ctx` 8.192;
- răspunsurile sînt în limba documentului (D67, confirmată);
- `think: false` nu e nevoie, fiindcă Gemma nu „gândește”;
- `app.ai.timeout-seconds` crește de la 180 la 300, fiindcă primul quiz pe un
  document a ajuns la 222 de secunde.

### 6.6 · Configurația

**Pe înțeles.** Setările stau într-un fișier din repo, iar secretele într-un
fișier care rămâne doar pe laptop. **Analogia:** rețeta e publică, dar cheia de la
cămară nu stă lipită pe ea. **Cât de greu:** ușor.

- **`application.properties`, în git,** ține tot în afară de parolă: baza, portul,
  `ddl-auto`, `open-in-view=false` și limitele de upload. Mai ține și valorile
  implicite pentru AI și token:

  ```properties
  app.ai.provider=fake
  app.ai.model=gemma3:1b
  app.ai.max-chars=12000
  app.ai.num-ctx=8192
  app.ai.timeout-seconds=180
  app.ai.chat-history=10
  app.auth.token-days=7
  app.uploads-dir=uploads
  ```

  Mai are linia `spring.config.import=optional:file:./application-local.properties`.
- **`application-local.properties`, în afara git-ului,** ține
  `spring.datasource.password` și orice valoare de mai sus suprascrisă local.
- **`application-local.example.properties`, în git,** e exemplul de completat.
- **Folderul de lucru** e `server\`, atât în IntelliJ, cât și cu `mvnw`. Calea
  relativă depinde de el.
- **Upload-ul:** `spring.servlet.multipart.max-file-size=20MB`,
  `max-request-size=21MB` și `server.tomcat.max-swallow-size=-1`. Fără ultima,
  Tomcat taie conexiunea la un fișier prea mare, iar clientul primește o eroare de
  rețea în loc de 413.
- **CORS:** doar `http://localhost:5173`, pe `/api/**` și pe `/ws` (D21).

### 6.7 · PDF-urile

**Pe înțeles.** PDF-ul se pune în dulap, iar textul din el se copiază în bază, ca
AI-ul să nu mai deschidă fișierul de fiecare dată. **Cât de greu:** ușor.

- **Biblioteca:** Apache PDFBox 3.0.x; ultima e 3.0.8, verificat pe Maven
  Central pe 20 octombrie. Se citește cu `Loader.loadPDF`, iar textul se scoate
  cu `PDFTextStripper`.
- **Numele de pe disc** e un UUID. Numele original stă doar în bază. Așa nu apar
  coliziuni și nici căi periculoase în numele fișierului.
- **Fără OCR.** Un PDF scanat primește `FAILED` (§5.4, 1).

### 6.8 · Dependențele serverului

Starter-ele sînt verificate pe Maven Central pe 20 octombrie, toate în 4.1.1:

| Dependența | De ce |
|---|---|
| `spring-boot-starter-webmvc` | REST; există deja |
| `spring-boot-starter-data-jpa` | JPA și Hibernate; există deja |
| `spring-boot-starter-validation` | `@Valid` |
| `spring-boot-starter-websocket` | WebSocket-ul |
| `mysql-connector-j` | MySQL; există deja |
| `lombok` | `@Getter`/`@Setter`; există deja |
| `spring-security-crypto` | **doar BCrypt**; versiunea 7.1.1 vine din Boot |
| `pdfbox` | textul din PDF |
| test: `spring-boot-starter-webmvc-test`, `-data-jpa-test` (există deja), `h2` | testele (§12) |

---

## 7 · Web-ul

**Pe înțeles.** Opt pagini în browser care cheamă API-ul și ascultă
WebSocket-ul. **Analogia:** vitrina magazinului: arată și primește comenzi, dar
nu ține marfa. **Cât de greu:** mediu. Componentele Vue sînt noi pentru Tudor, dar
tiparul se repetă de la o pagină la alta.

### 7.1 · Cum e construit

- **Stack-ul:** Vue 3, Vuetify, Vite, Vue Router și Axios. Versiunile exacte le
  fixează planul fazei 2, după verificare.
- **Componentele** se scriu cu `data()` și `methods`, ca la profesor (D13).
- **`src\api.js`** e singurul loc cu adresa serverului:
  - adresa vine din `VITE_API_URL`, implicit `http://localhost:8083/api`;
  - pune token-ul pe fiecare cerere;
  - la 401 șterge token-ul și trimite la login.
- **`src\ws.js`** deschide un singur WebSocket după login. Se reconectează după 3
  secunde dacă pică, și se închide la logout.
- **Token-ul** stă în `localStorage`, sub cheia `aistudyhub.token`, împreună cu
  numele afișat.
- **Fără bibliotecă de grafice.** Se folosesc tabele, bare cu `v-progress-linear`
  și `v-sparkline` din Vuetify.
- **Bara de sus** are numele utilizatorului, clopoțelul și „Ieșire”.

### 7.2 · Paginile

| # | Pagina | Ce face | Endpoint-uri |
|---|---|---|---|
| 1 | `/login` | login și cont nou, în două tab-uri | auth |
| 2 | `/courses` | lista cursurilor, cu căutare. Creare și editare într-o fereastră, ștergere cu confirmare | 1–4 |
| 3 | `/courses/:id` | documentele cursului, filtrate după stare și nume. Upload cu verificare de tip și mărime înainte de trimitere. Starea se actualizează live | 5, 7, complex 1 |
| 4 | `/documents/:id` | trei tab-uri: **Rezumat** (istoricul, „Generează”, „Încearcă din nou” la cele eșuate), **Chat** (conversațiile salvate, una nouă, mesajele, răspunsul live), **Quiz-uri** (lista, generare cu numărul de întrebări, ștergere, „Rezolvă”). Sus arată „AI-ul a văzut primele X din Y caractere” | 6, 8–15, complexe 2–4 |
| 5 | `/quizzes/:id/solve` | toate întrebările pe o pagină, apoi „Trimite”. Rezultatul arată scorul, răspunsurile corecte și explicațiile | 14, complex 5 |
| 6 | `/quizzes` | toate quiz-urile, filtrate după curs, cu căutare | 13 |
| 7 | `/progress` | media pe curs, cu bare; întrebările slabe; istoricul încercărilor, cu sparkline pe scoruri | complexe 6, 7, 16 |
| 8 | `/notifications` | lista notificărilor, marcate ca citite la click. Clopoțelul din bară arată numărul celor necitite, live | 17, 18 |

Rândurile cu `PROCESSING` arată un indicator de încărcare. Cele cu `FAILED`
arată mesajul de eroare.

### 7.3 · Cele 12 funcții din prompt

| # | Funcția | Unde |
|---|---|---|
| 1 | cont nou și login | pagina 1 |
| 2 | creare și administrare cursuri | pagina 2 |
| 3 | upload și listă de PDF-uri | pagina 3 |
| 4 | starea procesării | pagina 3, live |
| 5 | rezumat cu AI | pagina 4, Rezumat |
| 6 | întrebări despre document | pagina 4, Chat |
| 7 | quiz generat din document | pagina 4, Quiz-uri |
| 8 | rezolvare quiz și scor | pagina 5 |
| 9 | căutare și filtrare pe cursuri, documente, quiz-uri | paginile 2, 3, 6 |
| 10 | progres și istoric | pagina 7 |
| 11 | conversații salvate și redeschise | pagina 4, Chat |
| 12 | notificări | pagina 8 și clopoțelul |

**Complexe sînt 4:** chat-ul (6, 11), quiz-ul cu generare și rezolvare (7, 8),
progresul (10) și upload-ul cu stare live (3, 4). Minimul e 3.

**Create, view, filtered și edit** apar la cursuri și la documente.

---

## 8 · Android

**Pe înțeles.** Un al doilea ghișeu, în buzunar, cu trei operații. Vorbește cu
același server prin rețeaua locală. **Analogia:** biblioteca are și un
automat în hol. Nu face tot, dar împrumută rapid. **Cât de greu:** mediu. Partea
nouă e regula firului principal. E aceeași idee de fire, a treia oară în
proiect.

### 8.1 · Cum e construit

- **Stack-ul:** Java, ecrane XML, Retrofit cu convertor Gson, iar pentru
  WebSocket, OkHttp, care vine deja cu Retrofit.
- **`minSdk` 26,** adică Android 8 (D31). Telefonul lui Tudor se verifică la faza
  3.
- **Permisiunile:**
  - `INTERNET` și `VIBRATE`;
  - `POST_NOTIFICATIONS`, cerută la rulare pe Android 13+;
  - `android:usesCleartextTraffic="true"`, fiindcă serverul e pe HTTP, la o
    adresă care se schimbă.
- **Regula firului principal:** cererile de rețea pleacă pe alt fir. Cu Retrofit
  asta înseamnă `enqueue`, care întoarce rezultatul pe firul ecranului.
- **Token-ul și adresa serverului** stau în `SharedPreferences` (D14, D38).

### 8.2 · Ecranele și operațiile

| Ecranul | Ce face | Operația profesorului |
|---|---|---|
| Login | adresa serverului, ținută minte, plus email și parolă | — |
| Cursuri → documente | lista cursurilor, apoi documentele cursului filtrate după stare. La un document, ultimul rezumat `READY` și quiz-urile lui | **1. view filtrat** |
| Quiz | o întrebare pe ecran; la final se trimite tot și se arată scorul cu corecturile | **2. send data** |
| Notificări | lista celor necitite, cerută la deschidere; marcare ca citite | **3. notifications** |

**Notificările live:**

- WebSocket-ul se deschide după login. La fiecare eveniment salvat ca notificare,
  telefonul arată o notificare de sistem cu vibrație, pe un canal propriu.
- **Limita:** vin doar cu aplicația deschisă sau abia pusă în fundal. La
  redeschidere, aplicația cere notificările necitite. Firebase e exclus (D14).

**Rezervă:** un ecran de progres, cu `GET /progress/courses`.

### 8.3 · Conexiunea

| Unde | Adresa serverului |
|---|---|
| La prezentare | hotspot-ul laptopului, `http://192.168.137.1:8083` |
| Acasă | Wi-Fi-ul de acasă, cu IP-ul laptopului |
| Rezervă | cablul USB, cu `adb reverse tcp:8083 tcp:8083` și `http://localhost:8083` |

Windows Firewall are nevoie de o regulă de intrare pentru TCP 8083. Rețeaua
hotspot-ului poate fi marcată „publică”, deci regula trebuie să acopere și
profilul public. Ghidul de instalare acoperă toate trei căile.

---

## 9 · Maparea pe cerințele profesorului

**Pe înțeles.** Pentru fiecare cerință, ce o bifează. Lista asta devine
`docs\checklist-cerinte.md`, completată cu fișierele reale pe măsură ce se scriu.
**Cât de greu:** ușor.

| Cerința din README | Minimul | Ce o acoperă | Marja |
|---|---|---|---|
| Bază de date, tabele relaționate | 8 tabele, 3–4 coloane | 12 tabele, fiecare cu ≥4 coloane în afară de `id` (§4) | +4 |
| Endpoint-uri CRUD | 12 | 18 (§5.2) | +6 |
| Endpoint-uri complexe | 5, dintre care 2 cu query custom | 7, dintre care 2 cu query custom (§5.4); rezervă: `/progress/history` | +2 |
| Server activ | WebSocket, notificări etc. | `/ws` plus tabelul `notifications` (§6.4) | — |
| Frontend: create, view, view filtered, edit | toate | cursuri și documente (§7.3) | — |
| Funcții frontend | 10, dintre care 3 complexe | 12, dintre care 4 complexe (§7.3) | +2 / +1 |
| Mobil | 3 operații | view filtrat, send data, notificări (§8.2); rezervă: progres | — |
| AI integrat și folosit corect | — | rezumat, chat, quiz; limita afișată; JSON validat cu reîncercare; erori ca stări `FAILED` (§6.5) | — |
| Diagrame | bloc, use-case, secvență | `docs\diagrame\` (§13), plus diagrama bazei | +1 |
| Nimic tipărit | — | totul în `docs\` | — |
| Consistență | fără editări manuale în bază | §4.4 și D25 | — |
| Prezentare | funcții, cod, diagrame, AI coding vs vibe coding | ghidul de prezentare (§13, §14) | — |
| Bonus | 1p pentru prezentarea înainte de vacanță | ținta proiectului | — |

---

## 10 · Fazele

**Pe înțeles.** Șase etape, în ordinea orelor profesorului: întâi serverul, apoi
web-ul, telefonul, AI-ul adevărat și prezentarea. **Cât de greu:** —.

| Faza | Ce construim | Ce scrie Tudor | Ce învață | „Gata” înseamnă |
|---|---|---|---|---|
| **0. Pregătirea** | pașii 1–3 sînt gata din 18 octombrie. Rămân: 4, parola scoasă din cod (§6.6); 5, pornirea din IntelliJ; 6, git în `SCD-Proiect\`, repo privat `AIStudyHub` și primul commit | rulează pașii | cum pornește Spring Boot | serverul pornește din IntelliJ, fără parolă în git, iar primul commit e pe GitHub |
| **1. Serverul** | tot API-ul cu „AI-ul fals”, WebSocket-ul, testele de logică, colecția Postman; `pkg` se șterge (D33) | CRUD-urile repetate | drumul cererii, firele, WebSocket-ul, query-urile | toate cele 28 de endpoint-uri merg din Postman; testele trec; o cerere WebSocket din Postman primește evenimentele |
| **2. Web-ul** | cele 8 pagini | paginile cu liste și formulare | componente Vue, Axios, rutare | toate cele 12 funcții merg după lista de verificare de mână |
| **3. Android** | login, cursuri, quiz, notificări | ecranul de cursuri | ecrane, firul principal, Retrofit | cele 3 operații merg pe telefonul real, prin hotspot |
| **4. AI-ul real** | Ollama, măsurarea modelelor, prompturile, limita și `num_ctx`, `OllamaClient` | ajustează prompturile | cum vorbești cu un model, de ce fără RAG | demo-ul din §14 merge cu modelul ales |
| **5. Prezentarea** | diagramele finale, ghidurile, checklist-ul, repetiția | repetiția | — | repetiția trece de la cap la coadă |

**Măsurarea de la faza 4** se face pe 2–3 PDF-uri reale de curs. Pentru fiecare
model se măsoară timpul unui rezumat și al unui quiz de 5 întrebări, plus câte
quiz-uri din 5 trec de validare din prima. Câștigă modelul care dă quiz-uri
valide într-un timp suportabil la prezentare. Rezultatele intră în jurnal.

**Ritmul:** termenul e prezentarea înainte de vacanța de iarnă. Data vacanței și
datele orelor 3–7 nu sînt știute încă, deci planurile pornesc fără ele.

---

## 11 · Metoda de lucru

**Pe înțeles.** La fiecare tipar nou, Claude scrie primul exemplu și îl explică.
Repetițiile le scrie Tudor, iar Claude le revizuiește fără să le rescrie. Așa, la
prezentare Tudor explică cod scris de el. **Cât de greu:** —.

**Ce scrie fiecare:**

- **Cele 5 tipare:** CRUD; lucru în fundal plus notificare; autentificarea;
  notarea; query-urile custom. Primul exemplu din fiecare îl scrie Claude.
- **Părțile unice le scrie Claude:** WebSocket-ul, `OllamaClient` și extragerea
  din PDF.

**O sesiune de lucru:**

1. explicația pe înțeles, cu analogia;
2. primul exemplu, scris de Claude;
3. repetițiile, scrise de Tudor;
4. rulare, test și commit;
5. Tudor explică înapoi, cu cele patru întrebări: URL și metodă, ce face, pe unde
   trece prin cod, ce tabele atinge.

**La final de fază:**

- câteva endpoint-uri alese la întâmplare, explicate de Tudor;
- un exercițiu de modificare live, de exemplu un câmp nou la `Course`, de la tabel
  până în pagină;
- jurnalul fazei (§13).

**Dovada de AI coding:**

- commit-urile lui Claude poartă linia `Co-Authored-By` a lui Claude, iar ale lui
  Tudor sînt doar ale lui;
- jurnalul spune cine a scris ce;
- spec-ul, planurile din `docs\design\` și istoricul git arată procesul: cerințe,
  spec, plan, cod revizuit.

**Explicațiile nu afirmă niciodată că Tudor a înțeles ceva** în locul lui.
Comentariile din cod stau doar la logica neevidentă.

---

## 12 · Testele

**Pe înțeles.** Testele automate păzesc logica: notarea, validarea, limita,
token-ul și query-urile. Ecranele le verificăm cu ochii, după o listă. **Cât de
greu:** mediu.

**Teste automate, cu JUnit și Mockito,** testul scris înaintea codului:

| Ce | Cum |
|---|---|
| notarea încercării: scor, răspunsuri lipsă sau duble, opțiuni invalide | unitar, cu Mockito |
| `QuizValidator`: număr greșit, variantă goală, răspuns în afara A–D | unitar |
| `TextLimiter`: sub limită, peste limită, tăietura la spațiu | unitar |
| token-ul: generare, expirare, logout | unitar |
| cele două query-uri custom | `@DataJpaTest` pe H2, cu date puse de test |
| ștergerea unui quiz cu încercări (§4.3) | `@DataJpaTest` pe H2 |
| reîncercarea quiz-ului: invalid, apoi valid; invalid de două ori → `FAILED` | unitar, cu un `AiClient` fals |

**Verificate de mână:**

- toate endpoint-urile, cu colecția Postman, la faza 1;
- paginile web, după `docs\verificare-web.md`, la faza 2;
- ecranele Android, după `docs\verificare-android.md`, la faza 3.

---

## 13 · Documentația, în `docs\`

**Pe înțeles.** Tot ce cere profesorul, plus ce îl ajută pe Tudor să învețe și să
prezinte. Digital, nimic tipărit. **Cât de greu:** —.

| Fișierul | Ce e |
|---|---|
| `diagrame\bloc.md` | diagrama bloc, în Mermaid (D29) |
| `diagrame\use-case.drawio` și exportul `.svg` | diagrama use-case, în draw.io, ca să arate a UML adevărat |
| `diagrame\secventa-upload-quiz.md` | secvența „upload PDF → quiz”, în Mermaid |
| `diagrame\baza.md` și `schema.sql` | diagrama bazei, în Mermaid, făcută din schema exportată |
| `postman\` | colecția, cu fiecare endpoint marcat (§5.5) |
| `ghid-instalare.md` | MySQL, Ollama, setarea IntelliJ, Maven, Node, Android Studio, firewall-ul, hotspot-ul, `adb reverse`, pauza de OneDrive |
| `checklist-cerinte.md` | fiecare minim, cu endpoint-ul, pagina și fișierul care îl bifează (§9) |
| `explicatii\` | câte o explicație pe înțeles pentru fiecare componentă |
| `jurnal.md` | pe faze: ce s-a construit, ce a scris Tudor, ce de studiat, ce întrebări au rămas deschise |
| `ghid-prezentare.md` | scenariul demo-ului, codul de arătat, întrebările probabile cu răspunsurile lor, AI coding vs vibe coding, plus capitolul „Key Concepts” |
| `design\` | copii ale spec-ului și planurilor (D30) |

**Capitolul „Key Concepts”** urmează lista din README. Pentru fiecare concept
spune unde apare în proiect:

- JDK;
- Spring și dependency injection;
- API, endpoint, Postman;
- JSON;
- HTTP și REST, cu GET, POST, PUT, DELETE;
- SQL și CRUD;
- ORM, Hibernate, JDBC, JPA.

**Documentația ține pasul cu codul.** O schimbare de cod care o contrazice o
actualizează în același commit.

---

## 14 · Prezentarea

**Pe înțeles.** Un singur fir de poveste, care atinge toate piesele în câteva
minute. **Cât de greu:** —.

**Demo-ul:**

1. Pe laptop urci un PDF; starea trece live din „se procesează” în „gata”.
2. Ceri un rezumat, apoi pui o întrebare în chat.
3. Ceri un quiz de 5 întrebări. Telefonul vibrează când e gata.
4. Rezolvi quiz-ul pe telefon.
5. Scorul apare live pe web, la Progres.

**Codul de arătat,** ales în ghid:

- drumul unei cereri CRUD;
- un query custom;
- lucrul în fundal;
- `AiClient` cu cele două implementări.

**Abaterile de la profesor, fiecare cu motivul ei:**

| Abaterea | Motivul |
|---|---|
| Vite în loc de Vue CLI | Vue CLI nu mai e dezvoltat, iar README-ul spune „orice framework” |
| Spring Boot 4.1 în loc de 3.3.4 | linia 3 nu mai primește patch-uri din 30 iunie 2026 |
| injecție prin constructor | e recomandarea Spring; dependențele se văd în constructor, iar testele creează clasa cu `new`, fără Spring |
| `@Getter`/`@Setter` în loc de `@Data` | `@Data` intră în buclă pe relații |
| DTO-uri în loc de entități | parola nu iese din server și nu apar bucle în JSON |
| `RestClient` în loc de `WebClient` | nu e nevoie de stack reactiv |
| un singur `api.js` | adresa serverului nu mai stă copiată în fiecare componentă |
| autentificare | profesorul n-are; fără ea, aplicația e de un singur om |
| doar un fragment din text în prompt, nu toată baza | profesorul pune toată baza în prompt; aici modelul mic are context limitat |
| Claude Code în loc de Copilot | spus deschis; procesul se vede în spec, planuri și git |

---

## 15 · Ce se schimbă în AIS-OS după aprobare

- **`Facultate\ai-study-hub\CLAUDE.md`:**
  - stadiul: spec-ul aprobat;
  - la D, trimiterea la spec ca sursă a deciziilor;
  - „De lămurit la spec” și „Presupunerile lui Claude” se scot, fiindcă sînt
    rezolvate aici, ca D12, D20, D33, D34 și D35;
  - la F, spec-ul nu mai e „nescris”.
- **`Facultate\CLAUDE.md`:** rândul SCD din A.
- **`Facultate\memory\stare.md`:** unde s-a rămas și pasul următor: pașii 4–6 din
  faza 0 și planul fazei 1.
- **`sesiuni\2026-10-03-ai-study-hub-brainstorming.md`:** un rând la „Schimbări
  după 3 octombrie”, care spune că de acum spec-ul e sursa.
- **Commit-ul spec-ului,** apoi `writing-plans` pentru faza 1.

---

## 16 · În afara scopului

- RAG, embeddings, căutare semantică;
- deploy; microserviciul de AI, un bonus de decis în decembrie;
- Spring Security, JWT, roluri, administrare de conturi;
- schimbarea parolei, parola uitată, emailuri;
- notificări cu aplicația Android închisă (Firebase), iOS;
- OCR pentru PDF-uri scanate; afișarea PDF-ului în aplicație;
- editarea întrebărilor generate; quiz-uri cu alt tip de întrebări decât grilă cu
  4 variante;
- HTTPS, rețele în afara celei locale;
- supraîncărcarea serverului de mai mulți utilizatori simultan;
- închiderea WebSocket-ului deschis cu un token la logout de pe alt dispozitiv.

---

## 17 · Deschise

Niciunul nu blochează faza 1.

| Ce | Când se lămurește |
|---|---|
| Data vacanței de iarnă și datele orelor 3–7 | le află Tudor; contează pentru ritmul planurilor |
| IDE-ul pentru web | la ora de Vue, după ce folosește profesorul |
| Licența educațională JetBrains, cu Ultimate gratuit | neverificată; contează doar dacă web-ul ajunge în IntelliJ |
| Microserviciul de AI, ca bonus | decembrie |
| Copilot | doar dacă profesorul îl cere explicit |

**Rezolvate:**

| Ce | Cum |
|---|---|
| Versiunea Android a telefonului lui Tudor | Android 17, pe 10 noiembrie; `minSdk` 26 rămâne (faza 3) |
| Modelul de ~4B candidat, limita de text, `num_ctx`, limba prompturilor | `gemma3:4b`, 8.000 de caractere, `num_ctx` 8.192, limba documentului; pe 10 noiembrie, după `docs\masurare-ai.md` din repo (§6.5) |

---

## 18 · Riscuri

| # | Riscul | Ce facem |
|---|---|---|
| R1 | OneDrive blochează fișiere la `npm install` sau la build | sincronizarea pusă pe pauză cât rulează comanda; scris în ghid |
| R2 | AI-ul pe procesor e lent la prezentare | măsurarea de la faza 4; quiz de 5 întrebări în demo; un PDF scurt, pregătit dinainte |
| R3 | modelul mic strică JSON-ul quiz-ului | schema în `format`, validare, o reîncercare, `FAILED` cu notificare |
| R4 | hotspot-ul sau firewall-ul nu merg în sală | `adb reverse` pe cablu, ca rezervă, încercat la repetiție |
| R5 | timpul, împărțit cu RC, licența și masterul | ordinea fazelor după orele profesorului; tăierile pregătite din §5.5 |
| R6 | Spring Boot 4.1 e nou, cu puține exemple pe net | documentația oficială; ce diferă de exemplele vechi se notează în jurnal |
| R7 | profesorul cere Copilot | se discută atunci; Claude Code e spus deschis de la început |

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
