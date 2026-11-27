# Verificarea aplicației Android, pe telefon

Lista de verificare a fazei 3. Se face pe telefonul real, Samsung Galaxy S24
(SM-S921B), cu serverul pornit din `server\`. Până la Task 7, telefonul e legat
prin USB, cu `adb reverse tcp:8083 tcp:8083`, iar adresa serverului din aplicație
e `localhost:8083`. Fiecare rând se bifează după ce ai văzut exact ce scrie după
săgeată.

Formatul: `- [ ] A<task>.<n> — <ce faci> → <ce trebuie să vezi>`.

## Task 1 · Proiectul și telefonul

- [x] A1.1 — Setări → Despre telefon → Versiune Android → 8.0 sau mai nouă. Pe
  telefon: Android 17.
- [x] A1.2 — aplicația pornită pe telefon prin USB → „AI Study Hub” cu „Hello
  World!”. Văzut de Tudor pe 10 noiembrie 2026; aplicația a fost instalată cu
  `./gradlew installDebug`.

## Task 2 · Rețeaua, sesiunea și login-ul

Înainte: serverul pornit și `adb reverse tcp:8083 tcp:8083`. Rândurile marcate
„verificat de Claude” au fost verificate pe 10 noiembrie 2026, pe telefon, prin
`adb`, cu contul de test `android@test.ro`.

- [ ] A2.1 — adresa `localhost:8083`, contul tău → „Bine ai venit, <nume>”.
  *Verificat de Claude.*
- [ ] A2.2 — parola greșită → `Toast` „Email sau parolă greșită”, rămâi pe login.
  *Verificat de Claude.*
- [ ] A2.3 — închizi aplicația din lista de recente și o redeschizi → intri direct,
  fără login. *Verificat de Claude, cu oprirea forțată a aplicației.*
- [ ] A2.4 — adresa `10.1.2.3:8083` → în cel mult 10 secunde, „Serverul nu
  răspunde.”. Ecranul nu se blochează între timp. *Verificat de Claude: butonul
  „Intră” e oprit cât așteaptă, câmpurile răspund la atingere, mesajul apare la 10
  secunde.*
- [ ] A2.5 — „Ieșire” → ecranul de login, cu adresa păstrată. *Verificat de Claude;
  după ieșire, Back nu mai duce înăuntru.*
- [ ] A2.6 — adresa `abc def` → „Adresa serverului nu e validă” sub câmp, fără
  cerere. *Verificat de Claude.*

## Task 3 · Notificările live

Evenimentele pot fi declanșate de pe web sau din Postman. Rândurile marcate
„verificat de Claude” au fost verificate pe 10 noiembrie 2026, prin `adb`, cu
evenimentele trimise din terminal.

- [ ] A3.1 — prima pornire după login → telefonul cere permisiunea de notificări; o
  accepți. *Fereastra apare: văzută de Tudor la A3.5. Acceptarea rămâne de văzut;
  permisiunea a fost dată înapoi de Claude cu `pm grant`.*
- [ ] A3.2 — cu aplicația deschisă, urci un PDF de pe web → telefonul vibrează și
  arată „Documentul „…” e gata.”. *Verificat de Claude: notificarea și vibrația
  250/150/250.*
- [ ] A3.3 — apeși **Home**, apoi generezi un quiz pe web → notificarea vine și cu
  aplicația în fundal. O atingi și se deschide „Notificări”. *Verificat de Claude:
  4 din 4 notificări în fundal, la 40 de secunde una de alta. Văzut de Tudor pe 10
  noiembrie: atingerea deschide „Notificări”.*
- [x] A3.4 — închizi aplicația din recente, generezi un rezumat pe web, apoi
  redeschizi → nicio vibrație cât a fost închisă (limita din spec §8.2), dar meniul
  arată „Notificări (n)”, iar lista conține rezumatul. *Văzut de Tudor pe 10
  noiembrie: 11 → 12; Claude a verificat că n-a vibrat și că serviciul s-a oprit.*
- [x] A3.5 — reinstalezi aplicația, refuzi permisiunea → apare `Toast`-ul o singură
  dată, iar lista „Notificări” merge. *Văzut de Tudor pe 10 noiembrie.*
- [x] A3.6 — atingi o notificare din listă → dispare, iar contorul din meniu scade la
  întoarcere. *Văzut de Tudor pe 10 noiembrie.*
- [ ] A3.7 — cât ești logat, în bara de notificări stă „Conectat. Notificările vin
  și cu aplicația în fundal.”, fără sunet; după „Ieșire” dispare. *Serviciul pornit,
  verificat de Claude cu `dumpsys`.*

## Task 4 · Ecranul de cursuri

Codul l-a scris Claude, nu Tudor, după decizia din 9 noiembrie („învățăm la
final”). Verificat de Claude pe 10 noiembrie 2026, prin `adb`.

- [ ] A4.1 — cursurile create pe web apar, în ordinea numelui. *Verificat de Claude:
  Algoritmi, Baze de date, Sisteme distribuite.*
- [ ] A4.2 — creezi un curs pe web, apoi te întorci pe telefon din „Notificări” →
  cursul nou e în listă. *Verificat de Claude.*
- [ ] A4.3 — atingi un curs → `Toast`-ul cu numele. *Verificat de Claude.*
- [ ] A4.4 — ștergi token-ul tău din `auth_tokens` în Workbench, apoi revii pe ecranul
  cursurilor din „Notificări”, cu Back → ajungi la login. În Logcat, WebSocket-ul
  încearcă de cel mult 5 ori, apoi se oprește. *Verificat de Claude: deja
  „Notificări” primește 401 și deschide login-ul; în Logcat, `LiveSocket: inchisa:
  1000 logout`, fără reîncercări, iar serviciul se oprește.*

## Task 5 · Documentele filtrate și rezumatul

Verificat de Claude pe 10 noiembrie 2026, prin `adb`, pe cursul de test „Sisteme
distribuite”, cu un document gata și unul eșuat. Cu `text.pdf` și `scanat.pdf`
rămâne de văzut.

- [ ] A5.1 — „SCD” → documentele lui; filtrul „Eșuat” → doar `scanat.pdf`.
  *Verificat de Claude: „Toate” arată ambele, „Eșuat” doar documentul eșuat, cu
  mesajul de eroare.*
- [ ] A5.2 — atingi `scanat.pdf` → „Documentul nu e gata.”. *Verificat de Claude.*
- [ ] A5.3 — `text.pdf` → rezumatul „[AI fals]…” și quiz-urile gata. *Verificat de
  Claude.*
- [ ] A5.4 — cu ecranul documentului deschis, generezi un quiz pe web → quiz-ul apare
  singur în listă, iar telefonul vibrează. *Verificat de Claude.*

## Task 6 · Quiz-ul pe telefon

Verificat de Claude pe 10 noiembrie 2026, prin `adb`, pe „Quiz de 5”.

- [ ] A6.1 — deschizi un quiz de 5 întrebări → „Întrebarea 1 din 5”, iar „Următoarea” e
  inactivă până alegi. *Verificat de Claude.*
- [ ] A6.2 — „Înapoi” păstrează răspunsul ales. *Verificat de Claude: B și C
  rămân bifate.*
- [ ] A6.3 — la final, „Trimite” → scorul și corecturile cu explicații. *Verificat de
  Claude: „Scor: 2 din 5”, cu verde și roșu.*
- [ ] A6.4 — la întrebarea 3 rotești telefonul → rămâi la întrebarea 3, cu răspunsurile
  de dinainte. *Verificat de Claude, cu rotirea forțată din `adb`; procesul și ecranul
  rămân aceleași.*
- [x] A6.5 — după trimitere, pe web, la „Progres”, încercarea apare fără refresh (spec
  §14, pasul 5). *Văzut de Tudor pe 10 noiembrie, prin hotspot.*
- [ ] A6.6 — dublu-atingere rapidă pe „Trimite” → în istoricul de pe web apare o singură
  încercare. *Verificat de Claude: două atingeri la câteva milisecunde, o singură
  încercare în `GET /api/attempts`.*

## Task 7 · Prin hotspot

Firewall-ul: regula „AI Study Hub 8083”, pusă de Tudor pe 10 noiembrie 2026.
Hotspot-ul: laptopul e `192.168.137.1`, telefonul `192.168.137.228`.

- [ ] A7.1 — prin hotspot, adresa `192.168.137.1:8083` și login → cursurile apar.
  *Verificat de Claude, după două reparații: permisiunea `ACCESS_LOCAL_NETWORK`
  din Android 17 și serverul pornit cu Java-ul din `Program Files`.*
- [x] A7.2 — cu hotspot-ul oprit, login-ul arată „Serverul nu răspunde.” în cel mult
  10 secunde. *Văzut de Tudor pe 10 noiembrie.*
- [x] A7.3 — pe Wi-Fi-ul de acasă, adresa `<IPv4 de la ipconfig>:8083` → login
  reușit. Pe 10 noiembrie, laptopul era `192.168.1.2`. *Văzut de Tudor pe 10
  noiembrie.*
- [x] A7.4 — demo-ul din spec §14: urci un PDF și ceri un quiz pe laptop → telefonul
  vibrează; rezolvi quiz-ul pe telefon → scorul apare pe web, la „Progres”, fără
  refresh și fără cablu. *Văzut de Tudor pe 10 noiembrie, cu web-ul și telefonul prin
  hotspot.*

## Faza 4 · AI-ul real

- [ ] A8.1 — demo-ul din spec §14 cu AI-ul real, cu încălzirea și telefonul prin
  hotspot → totul merge; timpii se notează în jurnal. *Amânat pe 11 noiembrie, la
  cererea lui Tudor; de făcut înainte de prezentare, în faza 5. Același demo a mers
  pe 10 noiembrie cu AI-ul fals (A7.4).*
