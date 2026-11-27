# Aplicația Android

Cum e făcută aplicația de pe telefon: ecranele, rețeaua și sesiunea. Fișierul
crește task cu task, pe măsură ce apar notificările, cursurile și quiz-ul.

## Pe înțeles

**Analogia: magazinul cu un singur casier.**

- **Un `Activity` e o cameră** a magazinului: camera de login, camera de
  cursuri. Un ecran, o cameră.
- **Un `Intent` e ușa** spre altă cameră. `startActivity(new Intent(this,
  CoursesActivity.class))` înseamnă „treci în camera de cursuri”.
- **Firul principal e casierul,** care n-are voie să plece de la casă. El
  desenează ecranul și răspunde la atingeri. Dacă pleacă după marfă, adică
  după o cerere de rețea, coada îngheață: ecranul nu mai răspunde. După câteva
  secunde, Android afișează „Aplicația nu răspunde” și o poate închide. E a
  treia oară în proiect când apare aceeași idee: `ServerMultifir` din laborator
  pornea un fir pe client, `@Async` din server mută lucrul greu în fundal, iar
  aici cererea de rețea pleacă pe alt fir decât ecranul.
- **Retrofit e curierul** care pleacă în locul casierului. Casierul îi dă
  comanda (`enqueue`) și servește mai departe. Când curierul se întoarce cu
  pachetul, i-l dă casierului, care abia atunci îl pune pe ecran.
- **Sesiunea e carnețelul** din sertarul casei: adresa laptopului, token-ul și
  numele. Rămâne acolo și după ce închizi aplicația.

**Cât de greu e de explicat:** mediu. Partea grea e firul principal; restul e
legătura dintre câteva clase.

## Tehnic

### Drumul unui login

1. `LoginActivity` citește adresa și o verifică cu `ServerAddress.parse`, pe
   telefon, fără nicio cerere. Dacă e greșită, sub câmp apare „Adresa
   serverului nu e validă”.
2. Dacă adresa diferă de cea ținută minte, o salvează și cere un client nou:
   `App.resetApi()`. Clientul vechi știe drumul vechi.
3. Oprește butonul „Intră”, ca să nu plece două cereri, și trimite
   `api().login(...).enqueue(new ApiCallback<>(this) {...})`.
4. Cererea pleacă pe un fir al lui OkHttp. Ecranul rămâne liber.
5. Răspunsul ajunge în `ApiCallback`, din nou pe firul ecranului. La succes:
   `session.save(...)`, apoi `CoursesActivity`, iar login-ul se închide.
6. Orice s-ar întâmpla, `onDone()` repornește butonul.

### `enqueue` față de `execute`

- **`execute()`** trimite cererea și **așteaptă** răspunsul pe firul care a
  chemat-o. Pe firul ecranului, Android o oprește din start, cu
  `NetworkOnMainThreadException`.
- **`enqueue(callback)`** pune cererea la coadă pe un fir din fundal și se
  întoarce imediat. Pe Android, Retrofit cheamă apoi callback-ul pe firul
  ecranului, deci acolo avem voie să atingem butoane și să arătăm `Toast`-uri.

În aplicație se folosește doar `enqueue` (spec §8.1).

### Interceptorul cu token-ul

`ApiClient` construiește Retrofit peste un `OkHttpClient` care are un
interceptor. Interceptorul e un ghișeu prin care trece fiecare cerere: dacă
sesiunea are token, pune `Authorization: Bearer <token>`. E același lucru ca
interceptorul de cerere din `api.js`, pe web.

Token-ul se citește la fiecare cerere, nu o dată la construire. După login,
clientul nu trebuie refăcut.

Timpii: 10 secunde ca să se lege de server, 30 ca să citească răspunsul. De
aici vine „Serverul nu răspunde.” în cel mult 10 secunde, când laptopul nu e
de găsit.

### `ApiCallback`: un singur loc pentru răspunsuri (D61)

Toate ecranele primesc răspunsurile prin aceeași clasă:

| Ce vine | Ce face |
|---|---|
| 2xx | `onSuccess(corpul)`, scris de ecran |
| 401 | golește sesiunea și deschide login-ul, peste orice alt ecran |
| alt cod | `Toast` cu mesajul serverului, din `{status, message}` |
| niciun răspuns | `Toast` „Serverul nu răspunde.” |
| la final, mereu | `onDone()` |

Excepție face `/auth/login`, exact ca pe web: acolo 401 înseamnă doar „Email
sau parolă greșită”, iar omul rămâne pe login și vede mesajul.

La 401, login-ul se deschide cu `FLAG_ACTIVITY_NEW_TASK |
FLAG_ACTIVITY_CLEAR_TASK`. Toate camerele deschise se închid, deci butonul
Back nu te mai duce înapoi înăuntru.

Dacă ecranul s-a închis cât a fost curierul pe drum, răspunsul e aruncat:
n-are unde ajunge.

### `SharedPreferences` și `Session`

`SharedPreferences` e un mic fișier cheie-valoare, privat aplicației. `Session`
ține în el trei lucruri: `server`, `token` și `displayName`, în fișierul
`aistudyhub`.

- La pornire, dacă există token, `LoginActivity` sare direct la cursuri.
- La „Ieșire”, aplicația anunță întâi serverul (`POST /auth/logout`), apoi
  șterge token-ul, oricum ar fi răspuns serverul. Adresa rămâne, ca să nu o
  scrii din nou. Ordinea contează: interceptorul pune token-ul pe cerere chiar
  în momentul plecării ei, deci un token șters prea devreme ar pleca lipsă.

### `ServerAddress` (D59)

Omul scrie adresa cum îi vine: `192.168.137.1`, `localhost:8083`,
`http://10.0.0.5:8083/api/`. `ServerAddress.parse` le aduce pe toate la aceeași
gazdă și același port. Portul lipsă devine 8083. Din ea ies:

- `apiBaseUrl()`: `http://h:p/api/`, cu `/` la final, cum cere Retrofit;
- `webSocketUrl()`: `ws://h:p/ws`;
- `display()`: `h:p`, ce se salvează și se arată.

Clasa nu folosește nimic din Android, deci se testează cu JUnit simplu:
`ServerAddressTest`, 6 teste.

### `App`: ce împart ecranele

`App extends Application` trăiește cât trăiește procesul, peste toate
ecranele. Ține sesiunea și clientul Retrofit. Orice ecran ajunge la ele cu
`App.get(this).session()` și `App.get(this).api()`.

### De ce `localhost:8083` pe telefon

Cât telefonul e legat prin USB, `adb reverse tcp:8083 tcp:8083` face ca portul
8083 de pe telefon să ducă la portul 8083 de pe laptop. Pentru telefon,
serverul e „la el acasă”. La prezentare se trece pe hotspot, cu adresa
laptopului, `192.168.137.1:8083` (Task 7).

### Bara de sus și marginile ecranului

De la Android 15, aplicațiile cu `targetSdk` 35 sau mai mare desenează pe tot
ecranul, inclusiv sub bara de stare și sub bara de navigare („edge-to-edge”).
Bara de sus pusă de temă ajungea peste conținut, iar primul câmp se ascundea
sub ea. De aceea:

- tema e `NoActionBar`;
- fiecare ecran își pune bara lui, `layout/toolbar.xml`, inclusă cu
  `<include>`, iar `Activity`-ul o face bară de sus cu
  `setSupportActionBar(...)`;
- rădăcina fiecărui layout are `android:fitsSystemWindows="true"`, adică își
  lasă singură loc pentru bara de stare și pentru bara de navigare.

## Notificările live (Task 3)

### Pe înțeles

- **`LiveSocket` e linia telefonică deschisă cu serverul.** Serverul sună pe ea
  când e gata un document, un rezumat sau un quiz. Linia stă în `App`, nu într-un
  ecran: ecranele se deschid și se închid des, iar linia trebuie să rămână
  deschisă cât treci de la unul la altul.
- **`Handler`-ul e tava dintre bucătărie și casier.** Mesajele vin pe un fir al lui
  OkHttp, adică în bucătărie. Ecranul îl poate atinge doar casierul, firul
  principal. `main.post(...)` pune mesajul pe tavă, iar casierul îl ia când are o
  clipă liberă.
- **Canalul de notificare e un sertar cu setări:** importanța, vibrația. Omul îl
  poate opri separat din setările aplicației.
- **Serviciul în prim-plan e un bilet de voie.** De la Android 14, o aplicație
  ieșită de pe ecran e înghețată după câteva secunde. Firele ei stau, deci linia
  nu mai primește nimic. Serviciul spune sistemului „lucrez și în fundal”, iar
  prețul e o notificare permanentă, „Conectat”.

**Cât de greu e de explicat:** mediu. Partea nouă e înghețarea din fundal.

### Tehnic

**Ce se întâmplă cu un eveniment:**

1. Serverul trimite JSON pe `/ws?token=...`, de exemplu
   `{"type":"QUIZ_READY","notificationId":42,"message":"Quiz-ul „…” e gata.", ...}`.
2. `LiveSocket.onMessage` îl citește cu Gson în `SocketEvent`, pe firul OkHttp.
3. `main.post(...)` îl mută pe firul ecranului.
4. Dacă are `notificationId`, `NotificationHelper.show` pune notificarea cu
   vibrație (D60). `CHAT_REPLY` n-are `notificationId`, deci nu sună.
5. Ascultătorii primesc evenimentul. `NotificationsActivity` reîncarcă lista. Se
   abonează în `onStart` și se dezabonează în `onStop`, ca un ecran închis să nu mai
   primească nimic.

**Reconectarea, ca pe web (D50):** `ReconnectPolicy` încearcă din nou la 3
secunde și renunță după 5 eșecuri la rând. O conexiune reușită golește contorul.
După „Ieșire”, `stop()` oprește tot. OkHttp trimite un ping la 25 de secunde. Dacă
pong-ul nu vine, linia e declarată moartă și se reface.

**Canalul:** `aistudyhub_live`, `IMPORTANCE_HIGH`, vibrația
`{0, 250, 150, 250}`, adică pauză, vibrație, pauză, vibrație. Pe Android 8+,
vibrația și sunetul țin de canal, nu de notificare.

**Permisiunea:** pe Android 13+, notificările cer `POST_NOTIFICATIONS`, cerută o
singură dată, la primul ecran de cursuri. Dacă e refuzată, aplicația merge mai
departe, iar lista „Notificări” are tot. Doar bara de sus a telefonului rămâne
goală.

**Serviciul în prim-plan, `LiveService`:**

- e de tipul `remoteMessaging`, „mesaje de la alt dispozitiv”, fără limită de timp
  (tipul `dataSync` are o limită de 6 ore pe zi pe Android 15+);
- pornește din `CoursesActivity`, fiindcă Android 12+ nu lasă un serviciu în
  prim-plan să pornească din fundal;
- se oprește la „Ieșire” și la 401;
- are `stopWithTask="true"`: aplicația închisă din lista de recente se oprește de
  tot.

Cum s-a văzut problema, pe 10 noiembrie: fără serviciu, din 4 evenimente trimise
cu aplicația în fundal a ajuns unul. În jurnalul telefonului apărea `freezing
<pid> aistudyhub.android`. Cu serviciul, au ajuns 4 din 4.

**De ce nu vin notificările cu aplicația închisă.** Închisă înseamnă fără proces,
deci fără linie. Aplicațiile mari folosesc Firebase Cloud Messaging: telefonul
ține o singură linie, a sistemului, spre Google, iar serverul trimite prin Google.
Asta ar fi cerut cont Firebase, un fișier de configurare și trimiterea de pe
server prin Google, adică încă un sistem de explicat. La redeschidere, meniul
arată „Notificări (n)”, cu ce a venit între timp (spec §8.2).

## Quiz-ul pe telefon (Task 6)

### Pe înțeles

- **`QuizSession` e foaia de răspunsuri,** iar ecranul doar o arată. Foaia ține
  minte la ce întrebare ești, ce ai bifat și când. Fiindcă nu știe nimic de
  Android, se verifică fără telefon, cu JUnit, exact ca `Grader` pe server.
- **Rotirea telefonului,** pentru Android, înseamnă de obicei „mobilă nouă”: dă
  jos camera și o construiește din nou, iar ce era în ea se pierde. Cu
  `configChanges`, îi spunem „lasă camera în picioare, mută doar mobila”.

**Cât de greu e de explicat:** ușor.

### Tehnic

**`QuizSession` (D58)** ține două tablouri, `chosen[]` și `answeredAt[]`, cu câte
un loc pentru fiecare întrebare. „Înapoi” doar schimbă indexul, deci răspunsurile
rămân. O schimbare de răspuns mută și ora lui. `toRequest()` construiește
`SubmitAttemptRequest`, cu orele în forma `yyyy-MM-dd'T'HH:mm:ss`, fără fus orar
(D51). Forma e scrisă explicit, fiindcă `LocalDateTime.toString()` taie `:00` de la
secunde. Testul: `QuizSessionTest`, 7 cazuri.

**`configChanges`.** Fără el, la rotire, `QuizActivity` e distrusă și creată din
nou, iar câmpul `session` ar fi pierdut. Alternativa era `onSaveInstanceState` sau
un `ViewModel`, adică mai mult cod de explicat pentru un singur ecran.

**Dubla atingere pe „Trimite”.** Butonul se dezactivează înainte să plece cererea,
deci a doua atingere nu mai găsește un buton activ. Pe telefon a ieșit o singură
încercare.

**Cum ajunge scorul pe web:**

1. Telefonul trimite `POST /api/quizzes/{id}/attempts`, prin REST.
2. Serverul notează (`Grader`), salvează încercarea și notificarea
   `ATTEMPT_GRADED`.
3. Pe WebSocket pleacă evenimentul spre toate liniile deschise ale omului,
   inclusiv spre browser.
4. Pagina „Progres” de pe web primește evenimentul și se reîncarcă singură.
