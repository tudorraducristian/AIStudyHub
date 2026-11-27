# Verificarea web-ului, de mână

Lista de verificare a fazei 2. Se face în browser, cu serverul pornit din `server\`
și web-ul pornit din `web\`, cu `npm run dev`. Fiecare rând se bifează după ce ai
văzut exact ce scrie după săgeată.

Formatul: `- [ ] W<task>.<n> — <ce faci> → <ce trebuie să vezi>`.

Rândurile marcate „verificat de Claude” au fost verificate fără browser, pe 9
noiembrie 2026, din terminal. Rămân de văzut și în browser.

## Task 1 · Proiectul pornește

- [ ] W1.1 — `npm run dev`, apoi deschizi `http://localhost:5173` → pagina se deschide
  cu titlul „AI Study Hub” în tab. *Verificat de Claude: pagina servită are
  `<title>AI Study Hub</title>`.*
- [ ] W1.2 — F12, tab-ul Console → nicio eroare roșie.
- [ ] W1.3 — cu `npm run dev` deja pornit, îl mai pornești o dată în alt terminal → al
  doilea se oprește cu `Port 5173 is already in use` (D49). *Verificat de Claude.*

## Task 2 · Login-ul și rutele

- [ ] W2.1 — `/courses` fără să fii logat → ajungi la `/login`. *Verificat de Claude în Chrome headless.*
- [ ] W2.2 — cont nou cu un email nou → intri direct, iar bara arată numele tău. *Verificat de Claude în Chrome headless.*
- [ ] W2.3 — login cu parola greșită → „Email sau parolă greșită”, rămâi pe login. *Verificat de Claude în Chrome headless.*
- [ ] W2.4 — logat, ștergi rândul tău din `auth_tokens` în Workbench, apoi apeși
  „Cursuri” → ajungi la login, fără erori repetate în Console. *Verificat de Claude în Chrome headless.*
- [ ] W2.5 — oprești serverul și încerci login-ul → „Serverul nu răspunde.”.
- [ ] W2.6 — „Ieșire” → ajungi la login; butonul Back al browserului nu te mai duce
  înăuntru. *Verificat de Claude în Chrome headless.*

## Task 3 · Cursurile

- [ ] W3.1 — creezi „SCD” și „Baze de date” → apar în ordinea numelui. *Verificat de Claude în Chrome headless.*
- [ ] W3.2 — „scd” în căutare → rămâne doar „SCD”. *Verificat de Claude în Chrome headless.*
- [ ] W3.3 — „Editează”, schimbi descrierea și „Salvează” → lista arată descrierea nouă. *Verificat de Claude în Chrome headless.*
- [ ] W3.4 — „Salvează” cu numele gol → mesajul serverului sau al formularului, iar
  fereastra rămâne deschisă. *Verificat de Claude în Chrome headless.*
- [ ] W3.5 — „Șterge”, apoi „Renunță” → cursul rămâne; „Șterge”, apoi „Șterge” → cursul
  dispare. *Verificat de Claude în Chrome headless.*

## Task 4 · Live, clopoțelul și pagina cursului

- [ ] W4.1 — urci `docs\pdf-test\text.pdf` → apare „Se procesează”, apoi, fără refresh,
  „Gata”, cu numărul de pagini; clopoțelul crește cu 1. *Verificat de Claude în Chrome headless.*
- [ ] W4.2 — urci `scanat.pdf` → „Eșuat”, cu „PDF-ul pare scanat”. *Verificat de Claude în Chrome headless.*
- [ ] W4.3 — alegi un `.txt` → „Alege un fișier PDF.”, iar tab-ul Network din F12 nu
  arată nicio cerere. *Verificat de Claude în Chrome headless.*
- [ ] W4.4 — filtrul „Eșuat” → rămâne doar `scanat.pdf`. *Verificat de Claude în Chrome headless.*
- [ ] W4.5 — două tab-uri deschise, pe două cursuri diferite. Urci în primul → al doilea
  nu se reîncarcă (tab-ul Network nu arată niciun `GET /documents` nou), dar
  clopoțelul crește în amândouă. *Verificat de Claude în Chrome headless, cu upload-ul trimis din pagina celui de-al doilea curs.*
- [ ] W4.6 — oprești serverul cu pagina deschisă → în Console apar cel mult 5 încercări
  de reconectare, apoi nimic. Repornești serverul și dai refresh → totul merge. *Verificat de Claude: după reîncercări apare „Conexiunea live s-a oprit după 5 încercări”.*

## Task 5 · Pagina documentului și rezumatul

- [ ] W5.1 — deschizi `text.pdf` → titlul, „Gata”, iar nota despre limită lipsește,
  fiindcă textul e scurt. *Verificat de Claude în Chrome headless.*
- [ ] W5.2 — „Generează rezumat” → apare „Se procesează”, apoi rezumatul „[AI fals]…”,
  fără refresh. *Verificat de Claude în Chrome headless.*
- [ ] W5.3 — pe `eroare-ai.pdf` → „Rezumatul a eșuat.”; „Încearcă din nou” mai adaugă un
  rezumat eșuat în listă. *Verificat de Claude în Chrome headless.*
- [ ] W5.4 — dublu-click rapid pe „Generează rezumat” → în tab-ul Network pleacă un
  singur `POST`. *Verificat de Claude în Chrome headless.*
- [ ] W5.5 — pe `scanat.pdf` → „Documentul nu e încă gata.”, iar butonul nu apare. *Verificat de Claude în Chrome headless.*

## Task 6 · Chat-ul

- [ ] W6.1 — „Conversație nouă”, apoi „Ce e un socket?” → mesajul apare, apoi „AI-ul
  scrie…”, apoi răspunsul „[AI fals] Ai întrebat: …”. *Verificat de Claude în Chrome headless.*
- [ ] W6.2 — refresh, apoi alegi conversația → ambele mesaje sînt acolo. *Verificat de Claude în Chrome headless.*
- [ ] W6.3 — două conversații. Trimiți în prima și treci repede pe a doua → răspunsul nu
  apare în a doua; în prima e acolo când revii. *Verificat de Claude în Chrome headless.*
- [ ] W6.4 — pe `eroare-ai.pdf` → „AI-ul n-a răspuns, scrie din nou.”. *Verificat de Claude în Chrome headless.*
- [ ] W6.5 — ștergi o conversație → dispare din listă. *Verificat de Claude în Chrome headless.*

## Task 7 · Quiz-urile documentului

- [ ] W7.1 — 6 întrebări, apoi „Generează quiz” → „Se procesează”, apoi „Gata”, cu 6
  întrebări, fără refresh. *Verificat de Claude în Chrome headless.*
- [ ] W7.2 — scrii 11 în câmp → câmpul nu acceptă, sau serverul răspunde cu un mesaj;
  niciun quiz nou. *Verificat de Claude: „Quiz-ul are între 3 și 10 întrebări.”, fără nicio cerere.*
- [ ] W7.3 — pe `eroare-ai.pdf` → quiz „Eșuat”, iar „Rezolvă” e inactiv. *Verificat de Claude în Chrome headless.*
- [ ] W7.4 — ștergi un quiz → dispare. *Verificat de Claude în Chrome headless.*

## Task 8 · Rezolvarea quiz-ului

- [ ] W8.1 — deschizi quiz-ul de 6 întrebări → F12, tab-ul Network, răspunsul la
  `GET /quizzes/<id>` nu conține `correctOption` și nici `explanation`. *Verificat de Claude în Chrome headless.*
- [ ] W8.2 — „Trimite răspunsurile” e inactiv până răspunzi la toate. *Verificat de Claude în Chrome headless.*
- [ ] W8.3 — răspunzi și trimiți → scorul, culorile și explicațiile; clopoțelul crește
  (`ATTEMPT_GRADED`). *Verificat de Claude în Chrome headless.*
- [ ] W8.4 — „Rezolvă din nou” → formularul gol; a doua trimitere face o încercare nouă. *Verificat de Claude în Chrome headless.*
- [ ] W8.5 — dublu-click rapid pe „Trimite răspunsurile” → un singur `POST`. *Verificat de Claude în Chrome headless.*

## Task 9 · Toate quiz-urile

- [ ] W9.1 — fără filtre, toate quiz-urile tale. *Verificat de Claude în Chrome headless.*
- [ ] W9.2 — alegi cursul „SCD” → doar quiz-urile lui. *Verificat de Claude în Chrome headless.*
- [ ] W9.3 — „curs” în căutare → cele cu „Curs” în titlu. *Verificat de Claude în Chrome headless.*
- [ ] W9.4 — „Rezolvă” deschide pagina de rezolvare. *Verificat de Claude în Chrome headless.*

## Task 10 · Progresul

- [ ] W10.1 — „SCD” are încercările și media; un curs fără încercări arată „—”. *Verificat de Claude în Chrome headless.*
- [ ] W10.2 — pagina e deschisă într-un tab. În alt tab trimiți o încercare → fără
  refresh, primul tab arată încercarea nouă în istoric și media schimbată. *Verificat de Claude: încercarea trimisă din afara paginii apare fără refresh, media trece de la 66,7% la 50%.*
- [ ] W10.3 — o întrebare greșită de două ori e prima în listă. *Verificat de Claude în Chrome headless.*

## Task 11 · Notificările

- [ ] W11.1 — lista are notificările de la upload, rezumat, quiz și încercare. *Verificat de Claude în Chrome headless.*
- [ ] W11.2 — click pe una necitită → nu mai e îngroșată, iar clopoțelul scade cu 1 pe
  loc. *Verificat de Claude în Chrome headless.*
- [ ] W11.3 — „Doar necitite” → rămân doar cele necitite. *Verificat de Claude în Chrome headless.*
- [ ] W11.4 — cu pagina deschisă, urci un PDF în alt tab → notificarea nouă apare fără
  refresh. *Verificat de Claude, cu un rezumat cerut din afara paginii.*

## Cele 12 funcții din spec §7.3

| # | Funcția | Pagina | Verificarea | Complexă |
|---|---|---|---|---|
| 1 | cont nou și login | `LoginPage` | W2.2, W2.3 | |
| 2 | creare și administrare cursuri | `CoursesPage` | W3.1–W3.5 | |
| 3 | upload și listă de PDF-uri | `CoursePage` | W4.1–W4.3 | da, cu 4 |
| 4 | starea procesării, live | `CoursePage` | W4.1, W4.2, W4.5 | da, cu 3 |
| 5 | rezumat cu AI | `DocumentPage`, Rezumat | W5.2, W5.3 | |
| 6 | întrebări despre document | `DocumentPage`, Chat | W6.1, W6.4 | da, cu 11 |
| 7 | quiz generat din document | `DocumentPage`, Quiz-uri | W7.1–W7.3 | da, cu 8 |
| 8 | rezolvare quiz și scor | `QuizSolvePage` | W8.1–W8.5 | da, cu 7 |
| 9 | căutare și filtrare | `CoursesPage`, `CoursePage`, `QuizzesPage` | W3.2, W4.4, W9.2, W9.3 | |
| 10 | progres și istoric | `ProgressPage` | W10.1–W10.3 | da |
| 11 | conversații salvate și redeschise | `DocumentPage`, Chat | W6.2, W6.3, W6.5 | da, cu 6 |
| 12 | notificări | `NotificationsPage` și clopoțelul | W11.1–W11.4, W4.1 | |

Complexele sunt 4: chat-ul (6, 11), quiz-ul cu generare și rezolvare (7, 8),
progresul (10) și upload-ul cu stare live (3, 4).

## Demo-ul de pe web, spec §14

Rulat de Claude pe 9 noiembrie 2026, în Chrome headless, fără nicio reîncărcare a
paginii. Pasul 4, rezolvarea pe telefon, a fost o cerere trimisă din afara paginii.

1. Upload „Curs 3” → „Se procesează”, apoi „Gata”, 1 pagină.
2. Rezumatul „[AI fals] Rezumat: …”; în chat, întrebarea și răspunsul.
3. Quiz de 5 întrebări → „Gata”, 5 întrebări.
4. Încercarea, 4 din 5.
5. La Progres: „SCD”, 1 încercare, 80%, plus rândul nou în istoric; clopoțelul
   crește cu 1.

## Faza 4 · AI-ul real

Cu `gemma3:4b`, pe procesor, cu laptopul la încărcător. Făcute de Tudor în browser,
pe 11 noiembrie 2026.

- [x] W12.1 — rezumat pe `eahp-laborator1-ro` → „Gata”, în română. Prima cerere a
  plătit și încărcarea modelului.
- [x] W12.2 — quiz de 5 pe același document → „Gata”, întrebări din laborator, cu
  explicații din document, în română.
- [x] W12.3 — în chat, „Ce este rezistența pneumatică” → răspuns din document, cu
  relația (1.1), în sub un minut.
- [x] W12.4 — „Care e capitala Australiei?” → „Documentul nu conține răspunsul la
  această întrebare.”
- [x] W12.5 — pe `abs-manual-en`: rezumatul, quiz-ul și chat-ul ies în engleză,
  deci reparația limbii (`DocumentLanguage`) merge. **Limită cunoscută:** la
  întrebarea în română „Ce face sistemul ABS”, modelul a înțeles „how to
  initiate” și a spus, pe nedrept, că documentul nu conține răspunsul; aceeași
  întrebare în engleză a primit un răspuns bun. Un model de 4B traduce uneori
  greșit întrebarea pusă în altă limbă decât documentul. Hotărârea lui Tudor: se
  păstrează ca limită, iar la prezentare întrebarea se pune în limba
  documentului.
- [x] W12.6 — „AI-ul a văzut primele 7.997 din 17.678 caractere.” pe
  `eahp-laborator1-ro`, și 7.995 din 14.132 pe `abs-manual-en`.
- [x] W12.7 — cu Ollama oprit, un rezumat → „FAILED”, cu notificarea „Rezumatul
  pentru … a eșuat.”. *Verificat de Claude prin API, pe 11 noiembrie.*
- [x] W12.8 — un quiz → „FAILED” după a doua încercare, cu notificarea „Quiz-ul … n-a
  putut fi generat.”. *Verificat de Claude prin API; în log, încercările 1 și 2.*
- [x] W12.9 — în chat → evenimentul live `CHAT_FAILED`, „AI-ul n-a răspuns, scrie din
  nou.”, pe care `ChatTab` îl arată sub conversație (drumul din W6.4). *Verificat de
  Claude prin API și în log.*

Serverul n-a căzut: după eșecuri, `GET /api/courses` răspunde 200. Cu Ollama pornit
din nou, rezumatul cerut din nou e gata în 61 s, în engleză, pe `abs-manual-en`.

**Priza (Step 5):** cu `app.ai.provider=fake` în `application-local.properties` și
serverul repornit, rezumatul e gata în 2 s, cu „[AI fals] Rezumat: …”, modelul
„fals”, fără nicio altă schimbare. Apoi s-a pus înapoi `ollama`. *Verificat de
Claude prin API.*

Observat în treacăt, fără legătură cu AI-ul: la scorul 0 din 5, caseta scorului
rămâne verde, cu bifă.
