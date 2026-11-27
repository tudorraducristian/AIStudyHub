# ai-study-hub, faza 2: web-ul — plan de implementare

> **Pentru agenți:** SUB-SKILL OBLIGATORIU: superpowers:subagent-driven-development
> (recomandat) sau superpowers:executing-plans, ca planul să fie executat task cu
> task. Pașii folosesc căsuțe (`- [ ]`) pentru urmărire.

**Ținta:** cele 8 pagini din spec §7.2 merg în browser peste API-ul din faza 1 și
acoperă cele 12 funcții din spec §7.3. Stările se schimbă live, prin WebSocket.

**Arhitectura:** o aplicație Vue 3 făcută cu Vite, în `web\`.

- **`api.js`** e singurul loc care știe adresa serverului și token-ul.
- **`ws.js`** ține conexiunea WebSocket și împarte evenimentele componentelor
  abonate.
- **`router.js`** trimite la login pe cine nu e autentificat.
- **Paginile** stau în `pages\`, iar bucățile refolosite în `components\`.

Fără teste automate pe ecrane (D18). Fiecare task își adaugă verificările de mână în
`docs\verificare-web.md`.

**Stack (D48):** Node 24.14, Vue 3.5.44, Vuetify 4.2.6, Vite 8.3.4, vue-router 5.4.0,
Axios 1.20.0, @vitejs/plugin-vue 6.0.10, vite-plugin-vuetify 2.1.3, @mdi/font
7.4.47.

**Spec:** `docs\superpowers\specs\2026-10-03-ai-study-hub-design.md`. Planul acoperă
faza 2 din spec §10 și pornește după planul fazei 1. Serverul trebuie să meargă,
cu toate cele 28 de endpoint-uri.

## Constrângeri globale

- **Folderul:** `SCD-Proiect\web\`. Comenzile npm pornesc de aici. Serverul rulează
  în paralel, din `server\`, cu `./mvnw -q spring-boot:run`.
- **Versiunile** sînt exacte în `package.json`, fără `^`, iar `package-lock.json`
  intră în git.
- **Portul** e 5173, cu `strictPort: true` (D49). CORS-ul serverului permite doar
  `http://localhost:5173`.
- **Stilul (D13):**
  - Options API: `data()`, `computed`, `methods`, `watch`, `mounted`, `unmounted`;
  - fără `<script setup>`, fără TypeScript, fără Pinia;
  - componentele au nume PascalCase, iar paginile se termină în `Page`.
- **Cererile** trec toate prin funcțiile din `src\api.js`. Nicio componentă nu
  importă `axios`.
- **Evenimentele live (D52):** o componentă se abonează cu `ws.subscribe(fn)` în
  `mounted` și se dezabonează în `unmounted`, cu funcția întoarsă. Fiecare
  componentă filtrează după `event.data` și reacționează doar la documentul,
  conversația sau quiz-ul ei.
- **Erorile** apar într-un `v-alert type="error"`, cu `errorMessage(err)` din
  `api.js`. Un buton care trimite o cerere are `:loading` și e dezactivat cât timp
  cererea e în zbor.
- **Ștergerile** cer confirmare, prin `ConfirmDialog`.
- **Orele:**
  - se afișează cu `formatDate` din `format.js`, în forma `20.10.2026, 14:30`;
  - se trimit serverului cu `localIso(date)`, în forma `2026-11-05T14:32:10`, fără
    fus orar (D51).
- **Textele interfeței** sînt în română, cu diacritice, exact cum le dă planul.
  Codul e în engleză. Vuetify are limba `ro` (D53).
- **Fără bibliotecă de grafice:** tabele, `v-progress-linear` și `v-sparkline`.
- **Metoda mixtă (spec §11).**
  - **Claude (exemplu explicat)** scrie codul și o explicație în `docs\explicatii\`.
  - **Tudor (repetiție)** scrie după indicii și după exemplul numit. Claude
    revizuiește fără să rescrie.
  - La final, Tudor explică pagina lui: ce endpoint-uri cheamă, ce ține în `data()`
    și la ce evenimente live reacționează.
- **Verificarea în browser** o face Tudor, după lista din `docs\verificare-web.md`,
  și îi trimite lui Claude ce a văzut. Claude pornește serverul și Vite în fundal și
  le oprește după.
- **Commit-urile:** ca în faza 1. Ale lui Claude au
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`, ale lui Tudor sînt ale
  lui. După fiecare task urmează `git push`.
- **Descărcări:** `npm install` aduce cam 80 MB în `web\node_modules\`. Se face doar
  după ce Tudor spune da. Cât rulează, sincronizarea OneDrive se pune pe pauză (R1).

## Completări la spec, făcute la scrierea planului

Intră în spec ca D48–D53, în același commit cu planul:

- **D48.** Versiunile web-ului sînt cele din „Stack”, exacte. Vuetify rămâne pe
  4.2.6, fiindcă 4.3.0 a ieșit pe 19 octombrie, cu o zi înainte de plan.
- **D49.** Vite pornește pe 5173 cu `strictPort`. Un port ocupat oprește pornirea,
  în loc să mute web-ul pe 5174, unde CORS l-ar bloca fără un mesaj clar.
- **D50.** WebSocket-ul web-ului se reconectează la 3 secunde și se oprește după 5
  încercări eșuate la rând. Orice 401 de la REST închide sesiunea și conexiunea.
- **D51.** Orele trimise serverului sînt ora locală, fără fus orar, fiindcă serverul
  lucrează cu `LocalDateTime`.
- **D52.** Componentele primesc evenimentele printr-un singur `ws.js`, cu
  `subscribe`. Tot prin el trec și evenimentele locale, de exemplu
  `NOTIFICATIONS_CHANGED`, pe care clopoțelul îl ascultă.
- **D53.** Componentele Vuetify se importă automat, prin `vite-plugin-vuetify`, iar
  textele lui proprii sînt în română (`vuetify/locale`).

## Unde trebuie să fie atent review-ul

Cinci situații care pot apărea repede, cu comportamentul așteptat. Fiecare are
verificarea ei în `docs\verificare-web.md`, scrisă de task-ul care o deține:

1. **Token-ul expiră sau e șters cât pagina e deschisă.** Prima cerere primește 401:
   sesiunea se golește, WebSocket-ul se închide, iar pagina ajunge la login, fără
   un șir de erori. Task 2, verificarea W2.4.
2. **Serverul e oprit.** Paginile arată „Serverul nu răspunde.”, nu o pagină albă
   sau un indicator care se învârte la nesfârșit. WebSocket-ul renunță după 5
   încercări. Task 2, W2.5, și Task 4, W4.6.
3. **Portul 5173 e deja ocupat.** `npm run dev` se oprește cu un mesaj despre port,
   nu pornește pe 5174. Task 1, W1.3.
4. **Dublu-click pe „Generează” sau pe „Trimite”.** Pleacă o singură cerere. Task 5,
   W5.4, și Task 8, W8.5.
5. **Vine un eveniment pentru alt document.** Pagina deschisă nu se reîncarcă și nu
   arată date străine. Task 4, W4.5.

---

## Structura fișierelor

```
web\
├── package.json, package-lock.json, vite.config.js, index.html
└── src\
    ├── main.js                    Vue, Vuetify (limba ro) și router-ul
    ├── App.vue                    bara de sus și locul paginilor
    ├── config.js                  API_URL și WS_URL, singurul loc cu adresa serverului
    ├── api.js                     toate cele 28 de cereri, plus errorMessage
    ├── session.js                 token-ul și numele, în localStorage
    ├── ws.js                      WebSocket-ul: connect, disconnect, subscribe, publish
    ├── router.js                  rutele și garda de login
    ├── format.js                  formatDate, localIso, statusLabel, statusColor
    ├── components\
    │   ├── ConfirmDialog.vue      confirmarea ștergerilor
    │   ├── StatusChip.vue         PROCESSING, READY, FAILED
    │   ├── NotificationBell.vue   clopoțelul din bară
    │   ├── AiLimitNote.vue        „AI-ul a văzut primele X din Y caractere”
    │   ├── SummaryTab.vue, ChatTab.vue, QuizzesTab.vue
    └── pages\
        ├── LoginPage.vue, CoursesPage.vue, CoursePage.vue, DocumentPage.vue,
        ├── QuizSolvePage.vue, QuizzesPage.vue, ProgressPage.vue, NotificationsPage.vue
docs\
├── verificare-web.md              lista de verificare, completată task cu task
└── explicatii\                    componente-vue.md, api-si-rutare.md, live-pe-web.md
```

Cele 8 pagini din spec §7.2 sînt cele din `pages\`, iar clopoțelul ține de pagina 8.

---

### Task 1: Proiectul web pornește

**Cine scrie:** Claude.

**Files:**
- Create: `web\package.json`, `web\vite.config.js`, `web\index.html`,
  `web\src\main.js`, `web\src\App.vue`
- Create: `docs\verificare-web.md`

**Interfaces:**
- Produces:
  - scripturile `dev` (`vite`) și `build` (`vite build`);
  - `vite.config.js` cu `vue()` și `vuetify({ autoImport: true })`, plus
    `server: { port: 5173, strictPort: true }`;
  - `main.js` cu `createVuetify({ locale: { locale: 'ro', messages: { ro } } })`, cu
    `ro` din `vuetify/locale`, plus importurile `vuetify/styles` și
    `@mdi/font/css/materialdesignicons.css`;
  - `index.html` cu `<html lang="ro">` și titlul `AI Study Hub`.

- [ ] **Step 1: Cere acordul pentru `npm install`**

Claude îi spune lui Tudor: cam 80 MB, în `web\node_modules\`, cu sincronizarea
OneDrive pe pauză. Așteaptă „da”.

- [ ] **Step 2: Scrie fișierele și instalează**

`dependencies`: `vue`, `vue-router`, `vuetify`, `axios`, `@mdi/font`.
`devDependencies`: `vite`, `@vitejs/plugin-vue`, `vite-plugin-vuetify`. Toate cu
versiunile din „Stack”.

Run: `npm install`
Expected: `added N packages`, fără `ERESOLVE`.

- [ ] **Step 3: Build-ul**

Run: `npm run build`
Expected: `✓ built in`, fără erori.

- [ ] **Step 4: Scrie `docs\verificare-web.md` cu primele verificări**

Formatul fiecărui rând: `- [ ] W<task>.<n> — <ce faci> → <ce trebuie să vezi>`.

- W1.1 — `npm run dev`, apoi deschizi `http://localhost:5173` → pagina se deschide
  cu titlul „AI Study Hub” în tab.
- W1.2 — F12, tab-ul Console → nicio eroare roșie.
- W1.3 — cu `npm run dev` deja pornit, îl mai pornești o dată în alt terminal → al
  doilea se oprește cu `Port 5173 is already in use` (D49).

- [ ] **Step 5: Tudor face W1.1–W1.3**

Claude pornește Vite în fundal, iar Tudor deschide browserul și trimite ce vede.

- [ ] **Step 6: Commit**

```bash
git add web/package.json web/package-lock.json web/vite.config.js web/index.html web/src docs/verificare-web.md
git commit -m "Web: proiectul Vue cu Vuetify si Vite porneste

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

---

### Task 2: API-ul, sesiunea, rutele și login-ul

**Cine scrie:** Claude, ca exemplu explicat pentru Axios și rutare.

**Files:**
- Create: `src\config.js`, `src\api.js`, `src\session.js`, `src\router.js`,
  `src\format.js`, `src\pages\LoginPage.vue`
- Modify: `src\main.js`, adică `.use(router)`; `src\App.vue`, adică bara de sus
- Create: `docs\explicatii\api-si-rutare.md`

**Interfaces:**
- Produces:
  - **`session.js`:** `getToken()`, `getDisplayName()`,
    `saveSession({ token, displayName })` și `clearSession()`. Cheile din
    `localStorage` sînt `aistudyhub.token` și `aistudyhub.displayName`.
  - **`config.js`:**
    - `API_URL` din `import.meta.env.VITE_API_URL`, implicit
      `http://localhost:8083/api`;
    - `WS_URL`, derivat din el: `http` devine `ws`, iar `/api` devine `/ws`, deci
      `ws://localhost:8083/ws`.
    - Nu importă nimic din proiect, ca `api.js` și `ws.js` să nu depindă unul de
      altul la încărcare.
  - **`api.js`:**
    - instanța Axios cu `baseURL: API_URL`;
    - interceptorul de cerere pune `Authorization: Bearer <token>`;
    - interceptorul de răspuns, la 401 pe orice cerere în afară de `/auth/login`,
      cheamă `clearSession()`, `ws.disconnect()` și `router.push('/login')`;
    - `errorMessage(err)` întoarce `err.response?.data?.message`, sau
      `"Serverul nu răspunde."` când nu există răspuns;
    - funcțiile, fiecare întorcând `response.data`:

      | Grupul | Funcțiile |
      |---|---|
      | cont | `register(body)`, `login(body)`, `logout()` |
      | cursuri | `getCourses(search)`, `createCourse(body)`, `updateCourse(id, body)`, `deleteCourse(id)` |
      | documente | `getDocuments({ courseId, status, search })`, `getDocument(id)`, `deleteDocument(id)`, `uploadDocument(courseId, file, title)` |
      | rezumate | `getSummaries(documentId)`, `createSummary(documentId)` |
      | conversații | `createConversation(documentId, title)`, `getConversations(documentId)`, `getConversation(id)`, `deleteConversation(id)`, `ask(conversationId, content)` |
      | quiz-uri | `getQuizzes({ courseId, documentId, search })`, `getQuiz(id)`, `deleteQuiz(id)`, `createQuiz(documentId, { questionCount, title })` |
      | încercări | `submitAttempt(quizId, { startedAt, answers })`, `getAttempts(quizId)` |
      | notificări | `getNotifications(unread)`, `markNotificationRead(id)` |
      | progres | `getCourseProgress()`, `getWeakQuestions(limit)` |

  - **`router.js`:**
    - rutele `/login` (`meta.public`), `/courses`, `/courses/:id`,
      `/documents/:id`, `/quizzes`, `/quizzes/:id/solve`, `/progress` și
      `/notifications`;
    - `/` și orice altă adresă duc la `/courses`;
    - garda trimite la `/login` dacă nu există token, iar de la `/login` la
      `/courses` dacă există. `router` e exportat.
  - **`format.js`:**
    - `formatDate(iso)`, cu `Intl.DateTimeFormat('ro-RO', { dateStyle: 'short', timeStyle: 'short' })`;
    - `localIso(date)`, care dă `YYYY-MM-DDTHH:mm:ss` în ora locală;
    - `statusLabel(s)`: `PROCESSING` → „Se procesează”, `READY` → „Gata”, `FAILED`
      → „Eșuat”;
    - `statusColor(s)`: `info`, `success`, `error`.
  - **`ws.js`,** deocamdată cu `connect()` și `disconnect()` goale. Task 4 le
    umple.

- [ ] **Step 1: Scrie `session.js`, `format.js`, `api.js` și `router.js`**

Rutele care nu au încă pagină arată temporar un `<div>` cu numele rutei. Fiecare
pagină reală le înlocuiește în task-ul ei.

- [ ] **Step 2: Scrie `LoginPage.vue`**

- Două tab-uri, „Intră în cont” și „Cont nou”, cu câmpurile Email și Parolă, iar la
  cont nou și Numele afișat.
- Butoanele sînt „Intră” și „Creează contul”. După cont nou se face login
  automat (spec §5.3).
- După login: `saveSession`, `ws.connect()`, apoi `router.push('/courses')`.
- Erorile serverului apar sub formular, de exemplu „Email sau parolă greșită”.

- [ ] **Step 3: Bara de sus din `App.vue`**

- Ascunsă pe `/login`.
- Are titlul „AI Study Hub” și link-urile „Cursuri”, „Quiz-uri” și „Progres”.
- În dreapta: numele afișat, apoi butonul „Ieșire”. Acesta cheamă `logout()`,
  ignoră erorile, apoi `clearSession()`, `ws.disconnect()` și duce la `/login`.

- [ ] **Step 4: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 5: Adaugă verificările W2.x și le face Tudor**

- W2.1 — `/courses` fără să fii logat → ajungi la `/login`.
- W2.2 — cont nou cu un email nou → intri direct, iar bara arată numele tău.
- W2.3 — login cu parola greșită → „Email sau parolă greșită”, rămâi pe login.
- W2.4 — logat, ștergi rândul tău din `auth_tokens` în Workbench, apoi apeși
  „Cursuri” → ajungi la login, fără erori repetate în Console.
- W2.5 — oprești serverul și încerci login-ul → „Serverul nu răspunde.”.
- W2.6 — „Ieșire” → ajungi la login; butonul Back al browserului nu te mai duce
  înăuntru.

- [ ] **Step 6: Explicația**

`docs/explicatii/api-si-rutare.md`. Pe înțeles: `api.js` e recepționerul care știe
toate numerele de telefon și prezintă legitimația (token-ul) la fiecare apel. Router-ul
e portarul de la intrare. Tehnic:

- interceptorii Axios;
- garda de rută;
- de ce o singură adresă a serverului;
- unde apar GET, POST, PUT și DELETE, legat de „Key Concepts” (HTTP, REST, JSON).

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 7: Commit**

`Web: api.js, sesiunea, rutele si login-ul`, cu `Co-Authored-By`, apoi `git push`.

---

### Task 3: Cursurile (primul tipar de listă cu formular)

**Cine scrie:** Claude, ca exemplu explicat. E modelul pentru paginile din
task-urile 9, 10 și 11.

**Files:**
- Create: `src\pages\CoursesPage.vue`, `src\components\ConfirmDialog.vue`
- Create: `docs\explicatii\componente-vue.md`

**Interfaces:**
- Consumes: `getCourses`, `createCourse`, `updateCourse`, `deleteCourse`,
  `errorMessage`, `formatDate`.
- Produces: `ConfirmDialog`, cu props `modelValue` (boolean), `title` și `text`,
  plus evenimentele `update:modelValue` și `confirm`. Butoanele sînt „Renunță” și
  „Șterge”, iar cel de ștergere e roșu.

- [ ] **Step 1: Scrie `CoursesPage.vue`**

- **Titlul** e „Cursurile mele”, cu butonul „Curs nou”.
- **Căutarea** are eticheta „Caută după nume” și cere lista din nou la 300 ms după
  ultima tastă.
- **Lista:**
  - fiecare curs arată numele, descrierea și data;
  - click pe curs duce la `/courses/:id`;
  - fiecare are butoanele „Editează” și „Șterge”;
  - când e goală: „Niciun curs încă. Apasă «Curs nou».”.
- **Fereastra de creare și editare:**
  - titlurile sînt „Curs nou” și „Editează cursul”;
  - câmpurile sînt „Nume”, obligatoriu, cu maximum 100, și „Descriere”, cu maximum
    500, fiecare cu contor;
  - butoanele sînt „Renunță” și „Salvează”.
- **Confirmarea ștergerii:** „Ștergi cursul „<nume>” cu toate documentele,
  rezumatele, conversațiile și quiz-urile lui?”

- [ ] **Step 2: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 3: Adaugă verificările W3.x și le face Tudor**

- W3.1 — creezi „SCD” și „Baze de date” → apar în ordinea numelui.
- W3.2 — „scd” în căutare → rămâne doar „SCD”.
- W3.3 — „Editează”, schimbi descrierea și „Salvează” → lista arată descrierea nouă.
- W3.4 — „Salvează” cu numele gol → mesajul serverului sau al formularului, iar
  fereastra rămâne deschisă.
- W3.5 — „Șterge”, apoi „Renunță” → cursul rămâne; „Șterge”, apoi „Șterge” → cursul
  dispare.

- [ ] **Step 4: Explicația**

`docs/explicatii/componente-vue.md`. Pe înțeles: o componentă e un formular de hârtie
cu memorie proprie. `data()` e ce scrie pe formular, `methods` sînt butoanele, iar
`template` e cum arată foaia. Tehnic:

- ciclul `mounted`, apoi cererea, apoi `data`, apoi ecranul;
- `v-model`;
- props și evenimente, pe `ConfirmDialog`;
- de ce așteptăm 300 ms la căutare.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 5: Commit**

`Web: pagina cursurilor si confirmarea stergerii`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 4: Live pe web: WebSocket-ul, clopoțelul și pagina cursului

**Cine scrie:** Claude. WebSocket-ul e partea unică, iar upload-ul cu stare live e
prima funcție complexă.

**Files:**
- Modify: `src\ws.js`, `src\App.vue`, adică clopoțelul și `ws.connect()` la pornire
  dacă există token
- Create: `src\components\StatusChip.vue`, `src\components\NotificationBell.vue`,
  `src\pages\CoursePage.vue`
- Create: `docs\explicatii\live-pe-web.md`

**Interfaces:**
- Consumes: `WS_URL` din `config.js`, `getToken`, `getCourses`, `getDocuments`,
  `uploadDocument`, `deleteDocument`, `getNotifications`.
- Produces:
  - **`ws.js`,** care importă doar `config.js` și `session.js`:
    - `connect()` deschide `WS_URL + '?token=' + token`;
    - `disconnect()` închide conexiunea și oprește reconectarea;
    - `subscribe(fn)` întoarce funcția de dezabonare;
    - `publish(event)` trimite un eveniment local tuturor abonaților.
    - Fiecare mesaj de la server e parsat și dat abonaților ca `SocketEvent`.
    - **Reconectarea (D50):** după 3 secunde, cât timp există token și n-a fost
      `disconnect()`. Contorul de încercări eșuate la rând se resetează la fiecare
      `onopen`; după 5 eșecuri la rând, oprește reconectarea.
  - **`StatusChip`**, cu prop-ul `status`. La `PROCESSING` arată și un
    `v-progress-circular` mic.
  - **`NotificationBell`:**
    - un `v-badge` cu numărul necitite: `getNotifications(true).length`, afișat
      „50+” la 50;
    - crește cu 1 la orice eveniment cu `notificationId`;
    - se reîncarcă la `NOTIFICATIONS_CHANGED` (D52);
    - click duce la `/notifications`.

- [ ] **Step 1: Scrie `ws.js`, `StatusChip` și `NotificationBell`**

- [ ] **Step 2: Scrie `CoursePage.vue`**

- **Titlul** e numele cursului, luat din `getCourses()` după `id`. Dacă nu există:
  „Cursul nu există.” și un link „Înapoi la cursuri”.
- **Filtrele:**
  - un select „Stare”, cu Toate, Se procesează, Gata, Eșuat;
  - căutarea „Caută după titlu”, la 300 ms.
- **Upload-ul:**
  - `v-file-input`, cu `accept="application/pdf,.pdf"` și eticheta „Alege un PDF”;
  - câmpul „Titlu (opțional)” și butonul „Urcă”.
  - Înainte de trimitere, două verificări pe client, care nu trimit nicio cerere:
    - extensia nu e `.pdf`: „Alege un fișier PDF.”;
    - mărimea e peste `20 * 1024 * 1024`: „Fișierul depășește 20 MB.”.
  - După 202, documentul apare imediat în listă, cu „Se procesează”.
- **Tabelul:**
  - coloanele sînt Titlu, Stare (`StatusChip`), Pagini, Urcat la și acțiuni;
  - un document `FAILED` arată `errorMessage` sub titlu;
  - click pe rând duce la `/documents/:id`;
  - „Șterge” cere confirmare: „Ștergi documentul „<titlu>” cu rezumatele,
    conversațiile și quiz-urile lui?”.
- **Live:** la `DOCUMENT_READY` și `DOCUMENT_FAILED` cu
  `data.courseId === this.courseId`, lista se reîncarcă. Alte cursuri se ignoră.

- [ ] **Step 3: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 4: Adaugă verificările W4.x și le face Tudor**

- W4.1 — urci `docs\pdf-test\text.pdf` → apare „Se procesează”, apoi, fără refresh,
  „Gata”, cu numărul de pagini; clopoțelul crește cu 1.
- W4.2 — urci `scanat.pdf` → „Eșuat”, cu „PDF-ul pare scanat”.
- W4.3 — alegi un `.txt` → „Alege un fișier PDF.”, iar tab-ul Network din F12 nu
  arată nicio cerere.
- W4.4 — filtrul „Eșuat” → rămâne doar `scanat.pdf`.
- W4.5 — două tab-uri deschise, pe două cursuri diferite. Urci în primul → al doilea
  nu se reîncarcă (tab-ul Network nu arată niciun `GET /documents` nou), dar
  clopoțelul crește în amândouă.
- W4.6 — oprești serverul cu pagina deschisă → în Console apar cel mult 5 încercări
  de reconectare, apoi nimic. Repornești serverul și dai refresh → totul merge.

- [ ] **Step 5: Explicația**

`docs/explicatii/live-pe-web.md`. Pe înțeles: `ws.js` e centralista care ține linia
deschisă și dă mai departe fiecare apel la cine a cerut să fie anunțat. Tehnic:

- `subscribe` în `mounted` și dezabonarea în `unmounted`, ca să nu rămână abonați
  morți;
- filtrarea după `data`;
- reconectarea și de ce se oprește;
- legătura cu `NotificationSocketHandler` din server.

Apoi Claude i-o explică lui Tudor.

- [ ] **Step 6: Commit**

`Web: WebSocket-ul, clopotelul si pagina cursului cu upload live`, cu
`Co-Authored-By`, apoi `git push`.

---

### Task 5: Pagina documentului și tab-ul de rezumat

**Cine scrie:** Tudor, ca repetiție a Task 4: o listă care se schimbă live.

**Files:**
- Create: `src\pages\DocumentPage.vue`, `src\components\AiLimitNote.vue`,
  `src\components\SummaryTab.vue`

**Interfaces:**
- Consumes: `getDocument`, `getSummaries`, `createSummary`, `ws.subscribe`,
  `StatusChip`.
- Produces:
  - `DocumentPage`, cu `v-tabs` „Rezumat”, „Chat” și „Quiz-uri”, plus un
    `v-window`. Fiecare tab primește props-urile `documentId` (Number) și `ready`
    (Boolean). Tab-urile „Chat” și „Quiz-uri” arată deocamdată un text gol; le umplu
    task-urile 6 și 7.
  - `AiLimitNote`, cu props-urile `textLength` și `aiChars`. Când
    `aiChars < textLength` arată: „AI-ul a văzut primele <aiChars> din <textLength>
    caractere.”, cu numerele formatate cu `toLocaleString('ro-RO')`.

- [ ] **Step 1: Tudor scrie codul**

Indicii, fără soluție:

- **Antetul paginii:** titlul documentului, `StatusChip`, cursul cu link spre
  `/courses/:courseId` și `AiLimitNote`.
- **Documentul care nu e `READY`:** tab-urile arată „Documentul nu e încă gata.”,
  iar pagina ascultă `DOCUMENT_READY` pentru `data.documentId`.
- **Documentul care nu există (404):** „Documentul nu există.”.
- **`SummaryTab`:**
  - butonul „Generează rezumat”, cu `:loading`;
  - lista rezumatelor, cu cele mai noi întâi. Fiecare e un card cu data, modelul,
    `StatusChip` și textul, cu `white-space: pre-wrap`;
  - un rezumat `FAILED` arată „Rezumatul a eșuat.” și butonul „Încearcă din nou”;
  - la `SUMMARY_READY` și `SUMMARY_FAILED` cu `data.documentId` egal, lista se
    reîncarcă.
- **Modelul de urmat:** `CoursePage` din Task 4: încărcarea în `mounted`, abonarea și
  dezabonarea, plus filtrarea după `data`.

- [ ] **Step 2: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 3: Tudor adaugă verificările W5.x și le face**

- W5.1 — deschizi `text.pdf` → titlul, „Gata”, iar nota despre limită lipsește,
  fiindcă textul e scurt.
- W5.2 — „Generează rezumat” → apare „Se procesează”, apoi rezumatul „[AI fals]…”,
  fără refresh.
- W5.3 — pe `eroare-ai.pdf` → „Rezumatul a eșuat.”; „Încearcă din nou” mai adaugă un
  rezumat eșuat în listă.
- W5.4 — dublu-click rapid pe „Generează rezumat” → în tab-ul Network pleacă un
  singur `POST`.
- W5.5 — pe `scanat.pdf` → „Documentul nu e încă gata.”, iar butonul nu apare.

- [ ] **Step 4: Review, explicare, commit**

Claude revizuiește fără să rescrie. Tudor explică pagina, după regula din
constrângeri. Commit-ul lui Tudor, apoi `git push`.

---

### Task 6: Tab-ul de chat

**Cine scrie:** Claude, ca exemplu explicat. Mesajele vin live, iar răspunsul AI
ajunge pe alt drum decât întrebarea.

**Files:**
- Create: `src\components\ChatTab.vue`
- Modify: `src\pages\DocumentPage.vue`, adică tab-ul „Chat”

**Interfaces:**
- Consumes: `getConversations`, `createConversation`, `getConversation`,
  `deleteConversation`, `ask`, `ws.subscribe`.

- [ ] **Step 1: Scrie `ChatTab.vue`**

- **În stânga:**
  - butonul „Conversație nouă”;
  - lista conversațiilor, cu titlul și data;
  - cea selectată e evidențiată și are butonul „Șterge”, cu confirmarea „Ștergi
    conversația „<titlu>”?”.
- **În dreapta,** mesajele conversației selectate:
  - `USER` aliniate la dreapta, `AI` la stânga;
  - fiecare cu ora;
  - sub ele, un `v-textarea` „Întreabă ceva despre document”, cu
    `counter="2000"`, și butonul „Trimite”.
- **La trimitere:**
  - mesajul utilizatorului apare imediat, din răspunsul 202;
  - sub el apare „AI-ul scrie…”, iar „Trimite” se dezactivează până la răspuns.
- **Live:**
  - `CHAT_REPLY` cu `data.conversationId` egal cu cea selectată adaugă
    `data.message` și scoate „AI-ul scrie…”;
  - `CHAT_FAILED` scoate „AI-ul scrie…” și arată „AI-ul n-a răspuns, scrie din
    nou.”;
  - evenimentele altor conversații se ignoră.
- **Fără conversații:** „Nicio conversație încă. Apasă «Conversație nouă».”

- [ ] **Step 2: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 3: Adaugă verificările W6.x și le face Tudor**

- W6.1 — „Conversație nouă”, apoi „Ce e un socket?” → mesajul apare, apoi „AI-ul
  scrie…”, apoi răspunsul „[AI fals] Ai întrebat: …”.
- W6.2 — refresh, apoi alegi conversația → ambele mesaje sînt acolo.
- W6.3 — două conversații. Trimiți în prima și treci repede pe a doua → răspunsul nu
  apare în a doua; în prima e acolo când revii.
- W6.4 — pe `eroare-ai.pdf` → „AI-ul n-a răspuns, scrie din nou.”.
- W6.5 — ștergi o conversație → dispare din listă.

- [ ] **Step 4: Explicația**

Se adaugă în `docs/explicatii/live-pe-web.md`: drumul unei întrebări. Pleacă pe REST
cu 202, iar răspunsul vine pe WebSocket, ca în diagrama de secvență din spec §13.
Apoi Claude i-o explică lui Tudor.

- [ ] **Step 5: Commit**

`Web: chat-ul pe document, cu raspunsul live`, cu `Co-Authored-By`, apoi `git push`.

---

### Task 7: Tab-ul de quiz-uri

**Cine scrie:** Tudor, ca repetiție a Task 5: formular plus listă live.

**Files:**
- Create: `src\components\QuizzesTab.vue`
- Modify: `src\pages\DocumentPage.vue`, adică tab-ul „Quiz-uri”

**Interfaces:**
- Consumes: `getQuizzes({ documentId })`, `createQuiz`, `deleteQuiz`, `ws.subscribe`.

- [ ] **Step 1: Tudor scrie codul**

Indicii:

- **Formularul:**
  - `v-number-input` „Număr de întrebări”, cu `min="3"`, `max="10"` și valoarea
    implicită 5;
  - câmpul „Titlu (opțional)” și butonul „Generează quiz”, cu `:loading`.
- **Lista:**
  - fiecare quiz arată titlul, `StatusChip`, numărul de întrebări și data;
  - „Rezolvă” e activ doar la `READY` și duce la `/quizzes/:id/solve`;
  - „Șterge” cere confirmare: „Ștergi quiz-ul „<titlu>” cu toate încercările lui?”.
- **Live:** `QUIZ_READY` și `QUIZ_FAILED` cu `data.documentId` egal.
- **Modelul de urmat:** `SummaryTab` din Task 5.

- [ ] **Step 2: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 3: Tudor adaugă verificările W7.x și le face**

- W7.1 — 6 întrebări, apoi „Generează quiz” → „Se procesează”, apoi „Gata”, cu 6
  întrebări, fără refresh.
- W7.2 — scrii 11 în câmp → câmpul nu acceptă, sau serverul răspunde cu un mesaj;
  niciun quiz nou.
- W7.3 — pe `eroare-ai.pdf` → quiz „Eșuat”, iar „Rezolvă” e inactiv.
- W7.4 — ștergi un quiz → dispare.

- [ ] **Step 4: Review, explicare, commit**

Ca la Task 5, pasul 4.

---

### Task 8: Rezolvarea quiz-ului

**Cine scrie:** Claude, ca exemplu explicat. E formularul complex, cu răspunsul
corect ascuns până la trimitere (D17).

**Files:**
- Create: `src\pages\QuizSolvePage.vue`

**Interfaces:**
- Consumes: `getQuiz`, `submitAttempt`, `localIso`.

- [ ] **Step 1: Scrie `QuizSolvePage.vue`**

- **La încărcare:**
  - `startedAt = new Date()`;
  - dacă quiz-ul nu e `READY`: „Quiz-ul nu e încă gata.”;
  - dacă nu există: „Quiz-ul nu există.”.
- **Întrebările:**
  - fiecare e un card „Întrebarea <n> din <total>”, cu textul și un
    `v-radio-group` cu „A. <optionA>” … „D. <optionD>”;
  - la alegere se reține `answeredAt = new Date()` pentru întrebarea aceea.
- **„Trimite răspunsurile”:**
  - e activ doar când toate întrebările au răspuns și nu e deja în zbor;
  - trimite `{ startedAt: localIso(startedAt), answers: [{ questionId, chosenOption, answeredAt: localIso(...) }] }`.
- **Rezultatul,** în aceeași pagină:
  - „Scor: <score> din <total> (<procent>%)”;
  - la fiecare întrebare, varianta aleasă e verde dacă e corectă sau roșie dacă
    nu. Varianta corectă e verde, cu „(corect)”, iar sub ea stă explicația;
  - butoanele sînt „Rezolvă din nou”, care golește răspunsurile și repornește
    `startedAt`, și „Înapoi la document”.

- [ ] **Step 2: Build-ul**

Run: `npm run build`
Expected: `✓ built in`.

- [ ] **Step 3: Adaugă verificările W8.x și le face Tudor**

- W8.1 — deschizi quiz-ul de 6 întrebări → F12, tab-ul Network, răspunsul la
  `GET /quizzes/<id>` nu conține `correctOption` și nici `explanation`.
- W8.2 — „Trimite răspunsurile” e inactiv până răspunzi la toate.
- W8.3 — răspunzi și trimiți → scorul, culorile și explicațiile; clopoțelul crește
  (`ATTEMPT_GRADED`).
- W8.4 — „Rezolvă din nou” → formularul gol; a doua trimitere face o încercare nouă.
- W8.5 — dublu-click rapid pe „Trimite răspunsurile” → un singur `POST`.

- [ ] **Step 4: Explicația**

Se adaugă în `docs/explicatii/componente-vue.md`: un formular cu stare în două
etape, întâi răspunsurile, apoi rezultatul. Cum se construiește corpul cererii din
`data()` și de ce orele pleacă prin `localIso` (D51). Apoi Claude i-o explică lui
Tudor.

- [ ] **Step 5: Commit**

`Web: rezolvarea quiz-ului si rezultatul cu baremul`, cu `Co-Authored-By`, apoi
`git push`.

---

### Task 9: Toate quiz-urile

**Cine scrie:** Tudor, ca repetiție a Task 3.

**Files:**
- Create: `src\pages\QuizzesPage.vue`

**Interfaces:**
- Consumes: `getQuizzes({ courseId, search })`, `getCourses`, `deleteQuiz`.

- [ ] **Step 1: Tudor scrie codul**

Indicii:

- **Titlul** e „Toate quiz-urile”.
- **Filtrele:**
  - un select „Curs”, cu „Toate cursurile” plus lista din `getCourses()`;
  - căutarea „Caută după titlu”, la 300 ms.
- **Tabelul:**
  - coloanele sînt Titlu, Document, Curs, Stare, Întrebări, Creat și acțiuni;
  - acțiunile sînt „Rezolvă”, doar la `READY`, și „Șterge”, cu confirmare.
- **Lista goală:** „Niciun quiz încă. Generează unul din pagina unui document.”
- **Modelul de urmat:** `CoursesPage`.

- [ ] **Step 2: Build-ul și verificările W9.x**

- W9.1 — fără filtre, toate quiz-urile tale.
- W9.2 — alegi cursul „SCD” → doar quiz-urile lui.
- W9.3 — „curs” în căutare → cele cu „Curs” în titlu.
- W9.4 — „Rezolvă” deschide pagina de rezolvare.

- [ ] **Step 3: Review, explicare, commit**

Ca la Task 5, pasul 4.

---

### Task 10: Progresul

**Cine scrie:** Tudor, ca repetiție a Task 3, cu trei liste pe aceeași pagină.

**Files:**
- Create: `src\pages\ProgressPage.vue`

**Interfaces:**
- Consumes: `getCourseProgress`, `getWeakQuestions(10)`, `getAttempts()`,
  `ws.subscribe`, `formatDate`.

- [ ] **Step 1: Tudor scrie codul**

Indicii:

- **Titlul** e „Progresul meu”, cu trei carduri.
- **„Media pe curs”:**
  - un tabel cu Curs, Încercări și Media;
  - Media e un `v-progress-linear`, cu `:model-value="averagePercent"` și textul
    „<x>%”, sau „—” când e `null`.
- **„Întrebările greșite cel mai des”:**
  - o listă cu textul întrebării, quiz-ul și „greșită de <timesWrong> ori din
    <timesAnswered>”;
  - goală: „Nicio întrebare greșită încă.”.
- **„Istoricul”:**
  - un `v-sparkline` cu procentele încercărilor, de la cea mai veche la cea mai nouă.
    `getAttempts()` le dă de la cea mai nouă, deci lista se inversează;
  - sub el, un tabel cu Quiz, Scor („4 din 6”), Procent și Data.
- **Live:** la `ATTEMPT_GRADED`, toate trei se reîncarcă. Asta e demo-ul din spec
  §14, pasul 5.

- [ ] **Step 2: Build-ul și verificările W10.x**

- W10.1 — „SCD” are încercările și media; un curs fără încercări arată „—”.
- W10.2 — pagina e deschisă într-un tab. În alt tab trimiți o încercare → fără
  refresh, primul tab arată încercarea nouă în istoric și media schimbată.
- W10.3 — o întrebare greșită de două ori e prima în listă.

- [ ] **Step 3: Review, explicare, commit**

Ca la Task 5, pasul 4.

---

### Task 11: Notificările

**Cine scrie:** Tudor, ca repetiție a Task 3.

**Files:**
- Create: `src\pages\NotificationsPage.vue`

**Interfaces:**
- Consumes: `getNotifications`, `markNotificationRead`, `ws.subscribe`,
  `ws.publish`.

- [ ] **Step 1: Tudor scrie codul**

Indicii:

- **Titlul** e „Notificări”, cu un comutator „Doar necitite”.
- **Lista:**
  - fiecare notificare arată mesajul și data; cele necitite sînt îngroșate și au un
    punct colorat;
  - click pe una necitită → `markNotificationRead(id)`, apoi
    `publish({ type: 'NOTIFICATIONS_CHANGED' })`, ca să se actualizeze clopoțelul
    (D52);
  - goală: „Nicio notificare.”.
- **Live:** orice eveniment cu `notificationId` reîncarcă lista.

- [ ] **Step 2: Build-ul și verificările W11.x**

- W11.1 — lista are notificările de la upload, rezumat, quiz și încercare.
- W11.2 — click pe una necitită → nu mai e îngroșată, iar clopoțelul scade cu 1 pe
  loc.
- W11.3 — „Doar necitite” → rămân doar cele necitite.
- W11.4 — cu pagina deschisă, urci un PDF în alt tab → notificarea nouă apare fără
  refresh.

- [ ] **Step 3: Review, explicare, commit**

Ca la Task 5, pasul 4.

---

### Task 12: Verificarea fazei 2, de la cap la coadă

**Cine face:** Tudor rulează lista. Claude verifică, scrie jurnalul și actualizează
AIS-OS.

**Files:**
- Modify: `docs\verificare-web.md`, `docs\jurnal.md`
- Create: `docs\design\2026-10-20-ai-study-hub-faza-2.md`, o copie a planului (D30)
- Modify, în AIS-OS: `Facultate\ai-study-hub\CLAUDE.md`, `Facultate\memory\stare.md`

- [ ] **Step 1: Build-ul curat**

Run: `npm ci && npm run build`
Expected: `✓ built in`, fără avertismente de dependențe lipsă.

- [ ] **Step 2: Lista întreagă**

Tudor face toate verificările din `docs\verificare-web.md`, de la W1.1 la W11.4,
pe o bază cu date din fazele 1 și 2. Fiecare bifată intră în commit. Ce pică se
repară în task-ul care o deține, apoi lista se reia de la rândul acela.

- [ ] **Step 3: Cele 12 funcții din spec §7.3**

Claude completează în `docs\verificare-web.md` un tabel cu funcția, pagina și
verificarea W care o arată. Cele 4 complexe sînt marcate.

- [ ] **Step 4: Demo-ul de pe web**

Pașii 1–3 și 5 din spec §14, rulați doar în browser, cu rezolvarea făcută într-un
al doilea tab în locul telefonului.
Expected: totul merge fără refresh.

- [ ] **Step 5: Tudor explică înapoi**

Claude alege două pagini, una de-a lui Claude și una de-a lui Tudor. Tudor
răspunde: ce endpoint-uri cheamă, ce ține în `data()`, la ce evenimente reacționează
și ce se întâmplă la 401. Apoi exercițiul de modificare live din spec §11: câmpul
nou la `Course`, din faza 1, apare acum și în fereastra de editare. Se face pe o
ramură separată, care se șterge după.

- [ ] **Step 6: Jurnalul**

`docs/jurnal.md`, secțiunea `## Faza 2 · Web-ul · <data>`, cu cele patru paragrafe.
La „Cine a scris ce”, pe pagini.

- [ ] **Step 7: Commit și push**

`Faza 2: verificarea web-ului si jurnalul`, cu `Co-Authored-By`, apoi `git push`.

- [ ] **Step 8: AIS-OS**

- **`Facultate\ai-study-hub\CLAUDE.md`:**
  - la A, faza 2 gata;
  - la C, IDE-ul pentru web, dacă s-a ales la ora de Vue.
- **`Facultate\memory\stare.md`:** pasul următor e faza 3, Android.

Commit în AIS-OS, doar pe aceste fișiere.

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
