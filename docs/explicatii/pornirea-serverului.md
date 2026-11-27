# Pornirea serverului

Ce se întâmplă de la apăsarea pe **Run** în IntelliJ până la rândul
`Started ServerApplication`.

## Pe înțeles

**Analogia: deschiderea unui magazin dimineața.**

1. **Vine managerul.** E metoda `main` din `ServerApplication`. Nu face el munca,
   doar pornește ziua.
2. **Citește regulamentul.** Întâi `application.properties`, care e în git și
   spune unde e depozitul, cum se numește vânzătorul și la ce ușă se deschide.
   Apoi fișierul local, `application-local.properties`, cu cheia de la depozit,
   adică parola. Fișierul ăsta stă doar pe laptop, nu în git.
3. **Angajează oamenii și îi pune la posturi.** Spring caută clasele marcate ca
   „angajați” și le creează. Când un angajat are nevoie de altul, de exemplu un
   controller de un service, Spring i-l dă gata făcut. Asta e injecția de
   dependențe.
4. **Sună la depozit.** Se deschide conexiunea la MySQL, cu userul `tudor` și
   parola din fișierul local.
5. **Verifică rafturile.** Hibernate compară clasele-entitate cu tabelele din
   bază și le creează pe cele care lipsesc (`ddl-auto=update`). Deocamdată nu
   avem nicio entitate, deci nu e nimic de verificat.
6. **Descuie ușa.** Tomcat începe să asculte pe portul 8083. De acum serverul
   primește cereri.

**Cât de greu e de explicat:** ușor. E aceeași poveste la orice aplicație Spring
Boot.

## Tehnic

### Drumul, pas cu pas, cu rândul din log

Rândurile sunt din pornirea din IntelliJ, pe 9 noiembrie 2026.

| Pas | Ce se întâmplă | Rândul din log |
|---|---|---|
| 1 | IntelliJ rulează `java.exe` cu clasele din `server\target\classes` și jar-urile din `~\.m2\repository` (le-a adus Maven, după `pom.xml`). Folderul de lucru e `server\`. | `Starting ServerApplication using Java 21.0.6 ... started by 40747 in ...\SCD-Proiect\server` |
| 2 | `main` cheamă `SpringApplication.run(ServerApplication.class, args)`. Adnotarea `@SpringBootApplication` îi spune lui Spring să caute componente în pachetul `aistudyhub.server` și în subpachete, și să pornească autoconfigurarea. | (bannerul Spring Boot) |
| 3 | Se citesc setările. Nu e activ niciun profil, deci se folosește `default`. Linia `spring.config.import` aduce și fișierul local. | `No active profile set, falling back to 1 default profile: "default"` |
| 4 | Spring Data caută interfețe de tip repository. Găsește 0: `PackageRepository` e `class`, nu `interface`, deci nu contează. Se repară în faza 1, când `pkg` se șterge. | `Found 0 JPA repository interfaces.` |
| 5 | Se pregătește Tomcat, serverul web din interiorul aplicației, pe portul din `server.port`. | `Tomcat initialized with port 8083 (http)` |
| 6 | Hibernate pornește. HikariCP deschide conexiunile la MySQL prin driverul JDBC. Aici se folosește parola. | `HikariPool-1 - Added connection ...` și `Database version: 8.4.11` |
| 7 | Hibernate construiește `EntityManagerFactory`, piesa prin care JPA lucrează cu baza. | `Initialized JPA EntityManagerFactory for persistence unit 'default'` |
| 8 | Tomcat începe să asculte. | `Tomcat started on port 8083 (http) with context path '/'` |
| 9 | Gata. | `Started ServerApplication in 4.767 seconds` |

Dacă deschizi `http://localhost:8083/` în browser, primești 404. Serverul
răspunde, dar nu are încă nicio adresă: nu există niciun controller cu metode.

### `application.properties`, linie cu linie

| Linia | Ce face |
|---|---|
| `spring.datasource.url=jdbc:mysql://localhost:3306/bazadate?createDatabaseIfNotExist=true` | Unde e baza: MySQL pe laptop, portul 3306, baza `bazadate`. Dacă baza nu există, MySQL o creează. |
| `spring.datasource.username=tudor` | Contul de MySQL. Are drepturi doar pe `bazadate`. |
| `spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver` | Driverul JDBC, adică traducătorul dintre Java și MySQL. Vine din dependența `mysql-connector-j`. |
| `spring.jpa.hibernate.ddl-auto=update` | Hibernate creează sau completează tabelele după entități. Nu șterge nimic. |
| `server.port=8083` | Portul pe care ascultă Tomcat. |
| `spring.config.import=optional:file:./application-local.properties` | Citește și fișierul local, cu parola. `optional:` înseamnă că serverul pornește și fără el. `./` înseamnă relativ la folderul de lucru, adică `server\`. |
| `spring.jpa.open-in-view=false` | Conexiunea la bază se închide când se termină lucrul în service, nu abia după ce pleacă răspunsul. Fără linia asta, Spring scrie un avertisment la pornire. |

### De ce stă parola în alt fișier

`application.properties` intră în git, iar git-ul ajunge pe GitHub. O parolă
odată ajunsă în istoric rămâne acolo, chiar dacă o ștergi mai târziu. De aceea
parola stă în `server\application-local.properties`, pe care `.gitignore`-ul de
la rădăcină îl exclude. În repo stă doar exemplul,
`application-local.example.properties`, cu un text în locul parolei.

**Proba, făcută pe 9 noiembrie.** Fișierul local a fost redenumit temporar, iar
serverul a pornit fără el. Log-ul a spus:

```
Access denied for user 'tudor'@'localhost' (using password: NO)
```

`using password: NO` arată că parola chiar vine din fișierul local și din
niciun alt loc. Același mesaj apare și dacă IntelliJ pornește din alt folder de
lucru decât `server\`, pentru că atunci `./application-local.properties` nu mai
duce la fișier.

## Legătura cu „Key Concepts” din README-ul profesorului

- **Java, JDK:** pasul 1. JDK-ul 21 compilează codul în `target\classes`, iar
  `java.exe` îl rulează.
- **Maven:** tot pasul 1. `pom.xml` spune de ce jar-uri e nevoie, Maven le aduce
  în `~\.m2\repository`, iar IntelliJ le pune pe classpath.
- **Spring și injecția de dependențe:** pașii 2 și 3, „angajații puși la
  posturi”. Se vede pe cod abia din faza 1, când controller-ul primește service-ul
  prin constructor.
- **JDBC:** pasul 6. Driverul `com.mysql.cj.jdbc.Driver` și conexiunile
  HikariCP.
- **ORM, Hibernate, JPA:** pașii 6 și 7. Hibernate e implementarea, JPA e
  standardul. Lucrează efectiv din faza 1, când apar entitățile.
