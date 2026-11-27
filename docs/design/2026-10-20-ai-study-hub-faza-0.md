# ai-study-hub, faza 0: pregătirea, pașii 4–6 — plan de implementare

> **Pentru agenți:** SUB-SKILL OBLIGATORIU: superpowers:subagent-driven-development
> (recomandat) sau superpowers:executing-plans, ca planul să fie executat task cu
> task. Pașii folosesc căsuțe (`- [ ]`) pentru urmărire.

**Ținta:** serverul pornește din IntelliJ, parola de MySQL nu intră în git, iar
primul commit e pe GitHub, în repo-ul privat `ai-study-hub`.

**Arhitectura:** nu se scrie cod de produs. Parola trece din
`application.properties` într-un fișier local, ignorat de git și importat cu
`spring.config.import`. Repo-ul git stă la rădăcina `SCD-Proiect\`, deasupra lui
`server\`, ca să primească mai târziu și `web\`, `android\` și `docs\`.

**Stack:** Spring Boot 4.1.1, Java 21.0.6, Maven 3.10.0 prin `mvnw`, MySQL 8.4
(serviciul `MySQL84`), IntelliJ Community 2024.3, Git 2.48, GitHub CLI 2.96.

**Spec:** `docs\superpowers\specs\2026-10-03-ai-study-hub-design.md`. Planul
acoperă pașii 4–6 ai fazei 0 din spec §10. Pașii 1–3 sînt gata din 18 octombrie.
Fazele 1–5 au câte un plan propriu, scris după acesta.

## Constrângeri globale

- **Folderul proiectului:**
  `C:\Users\40747\OneDrive\Documents\Facultate\An 4\Semestrul 1\SCD-Proiect\`.
  Comenzile din plan sînt pentru Git Bash și pornesc din folderul ăsta, dacă nu
  scrie altfel.
- **Parola nu se afișează niciodată.** Nicio comandă nu tipărește
  `application-local.properties` sau valoarea parolei, iar fișierul nu se citește
  în conversație. Scripturile o mută și o compară fără s-o arate.
- **Fișierul local** e `server\application-local.properties`. Prima lui linie e un
  comentariu: dacă editorul pune un BOM la început, acesta strică doar comentariul,
  nu cheia parolei.
- **Linia de import** e exact
  `spring.config.import=optional:file:./application-local.properties`. Calea e
  relativă la folderul de lucru, care trebuie să fie `server\`, atât în terminal,
  cât și în IntelliJ (spec §6.6).
- **Porturile:** MySQL pe 3306, serverul pe 8083 (D21).
- **Fără dependențe noi și fără cod nou în `src\`.** `pkg` rămâne cum e și se
  șterge în faza 1 (D33).
- **Serverul pornit pentru verificări** rulează în fundal și se oprește după
  verificare. Se oprește după PID-ul care ascultă pe 8083: îl dă
  `netstat -ano | grep ":8083 .*LISTEN"`, iar oprirea se face cu
  `taskkill //PID <pid> //F //T`. Portul 8083 trebuie să fie liber când Tudor
  pornește din IntelliJ.
- **Commit-urile lui Claude** se termină cu
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Mesajele sînt în
  română, fără diacritice, ca la `flota-rc`.
- **Repo-ul GitHub e privat:** `tudorraducristian/ai-study-hub` (D30). Crearea lui
  e aprobată prin spec. După commit-urile unui task urmează `git push`.

## Unde trebuie să fie atent review-ul

Cinci situații care pot apărea repede, cu comportamentul așteptat. Fiecare are
verificarea ei în task-ul care o deține:

1. **Parola ajunge în git.** Nicio versiune a ei nu apare în fișierele urcate,
   nici în primul commit, nici pe GitHub. Verificarea e în Task 3, pasul 5.
2. **IntelliJ pornește din alt folder de lucru.** Atunci fișierul local nu se
   găsește, iar log-ul spune `Access denied for user 'tudor'@'localhost' (using
   password: NO)`. Simptomul e reprodus în Task 1, pasul 5, iar folderul de lucru
   se verifică în Task 2, pasul 5.
3. **Fișierul local e salvat cu BOM,** de exemplu din Notepad sau din PowerShell.
   Serverul se conectează la fel. Verificarea e în Task 1, pasul 6.
4. **Serverul e pornit de două ori,** o dată din terminal și o dată din IntelliJ. A
   doua pornire se oprește cu un mesaj clar despre portul 8083 ocupat, nu cu o
   eroare ascunsă. Prevenirea e în Task 2, pasul 1.
5. **Repo-ul iese public sau numele e deja luat.** Numele se verifică înainte de
   creare, iar vizibilitatea după. Verificările sînt în Task 3, pașii 7 și 9.

---

## Structura fișierelor

```
SCD-Proiect\
├── .gitignore                                  nou, la rădăcină
├── docs\design\                                nou: copii ale spec-ului și planului (D30)
│   ├── 2026-10-03-ai-study-hub-design.md
│   └── 2026-10-20-ai-study-hub-faza-0.md
├── docs\explicatii\pornirea-serverului.md      nou (Task 4)
├── docs\jurnal.md                              nou (Task 4)
└── server\
    ├── application-local.properties            nou, ignorat de git: parola
    ├── application-local.example.properties    nou, în git: exemplul de completat
    └── src\main\resources\application.properties   fără parolă, cu importul
```

`server\.gitignore` și `server\.gitattributes`, generate de start.spring.io, rămân
neatinse.

---

### Task 1: Parola iese din `application.properties` (pasul 4)

**Cine scrie:** Claude. E configurare, nu cod de produs.

**Files:**
- Modify: `server\src\main\resources\application.properties`
- Create: `server\application-local.properties` (ignorat de git)
- Create: `server\application-local.example.properties`

**Interfaces:**
- Produces: fișierul local cu cheia `spring.datasource.password`, citit prin
  importul de mai sus. Task 2 și Task 3 se bazează pe numele lui exact.

- [ ] **Step 1: Verifică punctul de plecare**

Run: `sc query MySQL84 | grep STATE; netstat -ano | grep ":8083 .*LISTEN" || echo "8083 liber"; grep -c "^spring.datasource.password=" server/src/main/resources/application.properties`
Expected: `RUNNING`, `8083 liber` și `1`. Dacă MySQL nu rulează, se oprește aici și
îi spune lui Tudor.

- [ ] **Step 2: Mută linia parolei în fișierul local, fără s-o afișezi**

Scriptul face trei lucruri, în ordinea asta:

1. scrie `server/application-local.properties` în UTF-8 fără BOM, cu prima linie
   `# Parola locala pentru MySQL. Fisierul nu intra in git.`, urmată de linia
   `spring.datasource.password=...` copiată întocmai din `application.properties`;
2. șterge linia din `application.properties`;
3. tipărește doar numărul de linii cu parola din fiecare fișier.

Run: `grep "^spring.datasource.password=" server/src/main/resources/application.properties | { printf '%s\n' '# Parola locala pentru MySQL. Fisierul nu intra in git.'; cat; } > server/application-local.properties && sed -i '/^spring\.datasource\.password=/d' server/src/main/resources/application.properties && grep -c "^spring.datasource.password=" server/application-local.properties server/src/main/resources/application.properties`
Expected: `server/application-local.properties:1` și
`server/src/main/resources/application.properties:0`.

- [ ] **Step 3: Adaugă în `application.properties` importul și `open-in-view`**

Două linii noi, la final:

```properties
spring.config.import=optional:file:./application-local.properties
spring.jpa.open-in-view=false
```

`open-in-view=false` vine din D35 și scoate avertismentul de la pornire.

- [ ] **Step 4: Pornește serverul din `server\`, în fundal, și verifică log-ul**

Run: `cd server && ./mvnw -q spring-boot:run`, în fundal. Apoi
`curl -s -o /dev/null -w "%{http_code}" http://localhost:8083/`.
Expected: log-ul conține `Tomcat started on port 8083` și `Started
ServerApplication`. Nu conține `Access denied` și nici `spring.jpa.open-in-view
is enabled by default`. `curl` dă `404`, fiindcă serverul răspunde, dar nu are
încă nicio adresă. Serverul se oprește după verificare.

- [ ] **Step 5: Arată că parola vine din fișierul local**

Redenumește temporar `server/application-local.properties` în
`application-local.properties.bak`, pornește serverul ca la pasul 4, apoi pune
numele înapoi.
Expected: log-ul conține `Access denied for user 'tudor'@'localhost' (using
password: NO)`. După ce numele e pus înapoi, `ls server/application-local.properties`
găsește fișierul.

- [ ] **Step 6: Arată că un BOM nu strică nimic**

Pune temporar un BOM la începutul fișierului local:
`printf '\xEF\xBB\xBF' | cat - server/application-local.properties > server/application-local.tmp && mv server/application-local.tmp server/application-local.properties`.
Pornește serverul ca la pasul 4, apoi scoate BOM-ul:
`sed -i '1s/^\xEF\xBB\xBF//' server/application-local.properties`.
Expected: cu BOM, serverul se conectează, cu `Started ServerApplication` și fără
`Access denied`. După scoatere, `head -c 3 server/application-local.properties | od -An -tx1`
nu mai începe cu `ef bb bf`.

- [ ] **Step 7: Scrie exemplul de completat**

`server/application-local.example.properties`, exact:

```properties
# Copiaza fisierul ca application-local.properties, in acelasi folder, si completeaza parola.
# application-local.properties nu intra in git. Pastreaza linia asta de comentariu prima.
spring.datasource.password=PAROLA_CONTULUI_TUDOR
```

Fără commit: git-ul apare abia în Task 3.

---

### Task 2: Pornirea din IntelliJ (pasul 5)

**Cine face:** Tudor, în IntelliJ. Claude pregătește portul și citește ieșirea pe
care i-o trimite Tudor.

**Files:** niciunul. IntelliJ își creează `server\.idea\`, ignorat de git.

**Interfaces:**
- Consumes: fișierul local și importul din Task 1.

- [ ] **Step 1: Claude verifică portul**

Run: `netstat -ano | grep ":8083 .*LISTEN" || echo "8083 liber"`
Expected: `8083 liber`. Dacă nu e liber, Claude oprește serverul pornit de el.

- [ ] **Step 2: Tudor deschide proiectul**

În IntelliJ: **File → Open**, alegi
`C:\Users\40747\OneDrive\Documents\Facultate\An 4\Semestrul 1\SCD-Proiect\server`
și apeși **OK**. La întrebarea despre încredere apeși **Trust Project**. Aștepți
să se termine bara de import Maven, jos în dreapta.

- [ ] **Step 3: Tudor alege JDK-ul**

**File → Project Structure → Project.** La **SDK** alegi JDK 21 din
`C:\Users\40747\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.6.7-hotspot`, cel
din `JAVA_HOME`, pe care îl folosește și `mvnw`. Dacă nu apare în listă: **Add
SDK → JDK...** și alegi folderul acesta. Apeși **OK**.

- [ ] **Step 4: Tudor pornește serverul**

Deschizi `src\main\java\aistudyhub\server\ServerApplication.java`. Apeși
triunghiul verde de lângă `public static void main` și alegi **Run
'ServerApplication.main()'**.

- [ ] **Step 5: Tudor verifică folderul de lucru și trimite ieșirea**

Din consola **Run**, de jos, copiezi ultimele 15 rânduri și le trimiți în
conversație. Apoi deschizi **Run → Edit Configurations... → ServerApplication** și
trimiți ce scrie la **Working directory**.
Expected, citit de Claude: `Tomcat started on port 8083` și `Started
ServerApplication`, fără `Access denied`. Folderul de lucru e `$MODULE_WORKING_DIR$`
sau calea lui `server\`. Dacă apare `using password: NO`, folderul de lucru e
greșit: se schimbă în calea lui `server\` și se repornește.

- [ ] **Step 6: Tudor oprește serverul**

Apeși pătratul roșu din consola **Run**.
Expected: Claude vede `8083 liber`, cu comanda de la pasul 1.

---

### Task 3: Git și GitHub (pasul 6)

**Cine face:** Claude.

**Files:**
- Create: `.gitignore`, la rădăcină
- Create: `docs\design\2026-10-03-ai-study-hub-design.md`, `docs\design\2026-10-20-ai-study-hub-faza-0.md`

**Interfaces:**
- Produces: repo-ul cu branch-ul `main` și remote-ul `origin` =
  `https://github.com/tudorraducristian/ai-study-hub.git`. Toate fazele următoare
  fac commit și push aici.

- [ ] **Step 1: Inițializează repo-ul la rădăcină**

Run: `git init -b main`
Expected: `Initialized empty Git repository in .../SCD-Proiect/.git/`.

- [ ] **Step 2: Scrie `.gitignore`-ul de la rădăcină**

Conținutul, după spec §3:

```gitignore
# Secrete si date locale
server/application-local.properties
server/uploads/

# Build
server/target/
web/node_modules/
web/dist/
android/.gradle/
android/build/
android/app/build/
android/local.properties

# IDE si sistem
.idea/
*.iml
.vscode/
Thumbs.db
desktop.ini
```

- [ ] **Step 3: Copiază spec-ul și planul în `docs\design\`**

Sursele sînt în `C:\Users\40747\OneDrive\Documents\AIS-OS\docs\superpowers\`:
`specs\2026-10-03-ai-study-hub-design.md` și
`plans\2026-10-20-ai-study-hub-faza-0.md`. Originalele rămân în AIS-OS (D30).

- [ ] **Step 4: Pune tot în index și verifică lista**

Run: `git add -A && git status --short && git check-ignore -v server/application-local.properties`
Expected:
- în listă sînt `.gitignore`, cele două fișiere din `docs/design/`,
  `server/.gitattributes`, `server/.gitignore`,
  `server/.mvn/wrapper/maven-wrapper.properties`,
  `server/application-local.example.properties`, `server/mvnw`, `server/mvnw.cmd`,
  `server/pom.xml` și cele 5 fișiere din `server/src/`;
- în listă **nu** sînt `server/application-local.properties`, `server/target/`,
  `server/HELP.md` și `server/.idea/`;
- `check-ignore` arată regula din `.gitignore`-ul de la rădăcină.

- [ ] **Step 5: Verifică faptul că parola nu e în ce urmează să intre în commit**

Run: `pw=$(sed -n 's/^spring\.datasource\.password=//p' server/application-local.properties | tr -d '\r'); git grep --cached -q -F -e "$pw" && echo "PAROLA GASITA" || echo "curat"; unset pw`
Expected: `curat`. La `PAROLA GASITA` se oprește totul: se scoate fișierul găsit
din index, cu `git rm --cached`, iar Tudor e anunțat. Dacă parola e foarte
scurtă, poate da o potrivire falsă. Atunci se caută cu
`git grep --cached -l -F -e "$pw"`, care arată doar numele fișierelor.

- [ ] **Step 6: Primul commit**

```bash
git commit -m "Scheletul serverului, cu parola in afara git-ului

Proiectul generat la ora 2, mutat in server/ pe 18 octombrie. Parola de
MySQL sta in application-local.properties, ignorat de git; exemplul de
completat e application-local.example.properties. In docs/design/ stau
copii ale spec-ului si ale planului fazei 0.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
```

Expected: `[main (root-commit) ...]` cu fișierele de la pasul 4.

- [ ] **Step 7: Verifică faptul că numele e liber pe GitHub**

Run: `gh repo view tudorraducristian/ai-study-hub 2>&1 | head -1`
Expected: `GraphQL: Could not resolve to a Repository...`. Dacă repo-ul există deja,
se oprește aici și îl întreabă pe Tudor.

- [ ] **Step 8: Creează repo-ul privat și urcă**

Run: `gh repo create tudorraducristian/ai-study-hub --private --source . --remote origin --push`
Expected: adresa `https://github.com/tudorraducristian/ai-study-hub` și branch-ul
`main` urcat.

- [ ] **Step 9: Verifică vizibilitatea și legătura**

Run: `gh repo view tudorraducristian/ai-study-hub --json visibility,defaultBranchRef -q '.visibility + " " + .defaultBranchRef.name'; git status -sb | head -1`
Expected: `PRIVATE main` și `## main...origin/main`.

---

### Task 4: Explicația, jurnalul și închiderea fazei

**Cine scrie:** Claude scrie explicația și jurnalul. Tudor explică înapoi.

**Files:**
- Create: `docs\explicatii\pornirea-serverului.md`
- Create: `docs\jurnal.md`
- Modify, în AIS-OS: `Facultate\ai-study-hub\CLAUDE.md`, `Facultate\memory\stare.md`

**Interfaces:**
- Produces: forma jurnalului, pe care o continuă toate fazele. Fiecare fază are o
  secțiune `## Faza N · <nume> · <data>`, cu patru paragrafe: **Ce s-a
  construit**, **Cine a scris ce**, **De studiat**, **Întrebări deschise** (spec
  §13).

- [ ] **Step 1: Scrie explicația pornirii serverului**

`docs/explicatii/pornirea-serverului.md` urmează regula spec-ului: întâi pe
înțeles, apoi tehnic.

- **Analogia:** deschiderea unui magazin dimineața. Managerul (`main`) citește
  regulamentul (`application.properties`, apoi fișierul local). Angajează
  oamenii și îi pune la posturi: componentele Spring și injecția de dependențe.
  Sună la depozit: conexiunea la MySQL. Verifică rafturile: Hibernate, cu
  `ddl-auto=update`. Descuie ușa: Tomcat pe 8083.
- **Partea tehnică:** drumul de la `SpringApplication.run` la `Started
  ServerApplication`, cu fișierul și linia din log pentru fiecare pas. Ce face
  fiecare linie din `application.properties`. De ce stă parola în alt fișier și
  ce s-a văzut la pasul 5 din Task 1.
- **Unde se leagă de „Key Concepts”** din README-ul profesorului: JDK, Maven,
  Spring și injecția de dependențe, JDBC.

- [ ] **Step 2: Tudor explică înapoi**

Claude îi cere lui Tudor să spună cu cuvintele lui ce se întâmplă de la Run până
la `Started ServerApplication`, apoi completează ce lipsește. Jurnalul notează doar
ce a explicat Tudor, fără să afirme că a înțeles în locul lui.

- [ ] **Step 3: Scrie jurnalul fazei 0**

`docs/jurnal.md`, cu secțiunea `## Faza 0 · Pregătirea · <data închiderii>`:

- **Ce s-a construit:** pașii 1–6, cu ce a ieșit din fiecare;
- **Cine a scris ce:** Tudor a creat contul de MySQL, a pornit serverul din
  IntelliJ și a explicat pornirea. Claude a reparat Maven-ul, a mutat proiectul,
  a scos parola și a făcut repo-ul;
- **De studiat:** explicația de la pasul 1 și `application.properties`;
- **Întrebări deschise:** cele rămase de la pasul 2.

- [ ] **Step 4: Commit și push**

```bash
git add docs/explicatii/pornirea-serverului.md docs/jurnal.md
git commit -m "Faza 0: explicatia pornirii serverului si jurnalul

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"
git push
```

Expected: `git status -sb` arată `## main...origin/main`, fără nimic în urmă.

- [ ] **Step 5: Actualizează AIS-OS**

- **`Facultate\ai-study-hub\CLAUDE.md`:**
  - la A, stadiul: faza 0 gata;
  - la C, git-ul și remote-ul, în locul lui „Fără git încă”, și pasul 5 confirmat
    în lista fazei 0;
  - la F, adresa repo-ului.
- **`Facultate\memory\stare.md`:** faza 0 gata; pasul următor e planul fazei 1,
  serverul.

Commit în AIS-OS, doar pe aceste două fișiere, cu `Co-Authored-By`.

## Legături

- Categoria: [[Facultate/CLAUDE|Facultate]]
- Proiectul: [[Facultate/ai-study-hub/CLAUDE|ai-study-hub]]
