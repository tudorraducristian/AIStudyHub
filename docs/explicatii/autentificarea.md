# Autentificarea

Cum știe serverul cine face o cerere. E tiparul 3 din cele cinci.

## Pe înțeles

**Analogia: brățara de la festival.**

1. **La intrare arăți biletul.** Ăsta e login-ul: emailul și parola.
2. **Primești o brățară cu un cod unic.** Ăsta e token-ul, un șir de 43 de
   caractere, valabil 7 zile.
3. **La fiecare scenă arăți brățara.** Fiecare cerere trimite token-ul în
   header-ul `Authorization: Bearer <token>`.
4. **Paznicul de la scenă verifică brățara.** E `AuthInterceptor`. Dacă brățara
   lipsește, e falsă sau a expirat, nu intri: 401.
5. **La plecare, brățara se taie.** Ăsta e logout-ul: token-ul se șterge din bază.
   Dacă ai și o brățară pe telefon, aceea rămâne valabilă.

Biletul, adică parola, nu se păstrează nicăieri în clar. Serverul ține doar o
„amprentă” a ei, din care parola nu se poate reconstitui.

**Cât de greu e de explicat:** mediu.

## Tehnic

### Drumul parolei

- **Contul nou**, `POST /api/auth/register`, ajunge în `AuthService.register`:
  1. verifică lungimea parolei în octeți, nu în caractere. BCrypt folosește doar
     primii 72 de octeți, iar o literă cu diacritice ocupă 2. O parolă de 37 de
     „ă” are 37 de caractere, dar 74 de octeți, deci primește 400;
  2. normalizează emailul: fără spații și cu litere mici, deci ` Ana@Test.ro `
     devine `ana@test.ro`;
  3. dacă emailul există, răspunde cu 409, `Emailul e deja folosit`;
  4. salvează în `users` hash-ul `passwordEncoder.encode(parola)`, nu parola.
- **Login-ul**, `POST /api/auth/login`, ajunge în `AuthService.login`:
  1. caută contul după emailul normalizat;
  2. compară parola primită cu hash-ul salvat, prin `passwordEncoder.matches`;
  3. emailul necunoscut și parola greșită dau **același** răspuns, 401,
     `Email sau parolă greșită`. Altfel, oricine ar putea afla ce conturi există.

**De ce BCrypt:** e lent intenționat, iar fiecare hash are o „sare” aleatoare.
Două conturi cu aceeași parolă au hash-uri diferite, iar ghicirea parolelor
dintr-o bază furată durează foarte mult.

### Drumul token-ului

| Pasul | Unde | Ce se întâmplă |
|---|---|---|
| `issue` | `TokenService` | 32 de octeți din `SecureRandom`, scriși în Base64 URL: 43 de caractere. Se salvează în `auth_tokens`, cu `expires_at` peste 7 zile (`app.auth.token-days`). |
| header-ul | clientul | trimite `Authorization: Bearer <token>` la fiecare cerere. |
| `preHandle` | `AuthInterceptor` | lasă să treacă `OPTIONS`, citește header-ul și cheamă `findUserId`. Fără token valid aruncă `ApiException.unauthorized`. Altfel pune `userId` și `token` în cerere. |
| `findUserId` | `TokenService` | caută token-ul. Dacă a expirat, îl șterge și răspunde că nu există. |
| controller-ul | de exemplu `AuthController.logout` | ia ce a pus paznicul, cu `@RequestAttribute(AuthInterceptor.TOKEN)`. |
| `revoke` | `TokenService` | șterge rândul din `auth_tokens`. Doar pe acesta, deci celelalte dispozitive rămân logate. |

**Unde stă paznicul:** în `WebConfig.addInterceptors`, pe `/api/**`, fără
`/api/auth/register` și `/api/auth/login`. La acestea două, token-ul încă nu
există.

**De ce trec cererile `OPTIONS`:** înainte de o cerere cu header-ul
`Authorization`, browserul trimite o pre-verificare CORS, fără token. Dacă ar
primi 401, browserul ar bloca și cererea adevărată.

### De ce nu Spring Security (D5)

Spring Security face aceleași lucruri, dar printr-un lanț de filtre configurat
din adnotări și clase pe care nu le scriem noi. La prezentare, fiecare pas
trebuie arătat în cod. Aici sunt patru clase scurte: `TokenService`,
`AuthService`, `AuthInterceptor` și `AuthController`. Din Spring Security
folosim doar biblioteca `spring-security-crypto`, pentru BCrypt.

### Ce s-a văzut pe viu, pe 9 noiembrie

| Cererea | Răspunsul |
|---|---|
| cont nou `ana@test.ro` | 201 |
| același cont, scris `Ana@Test.ro` | 409, `Emailul e deja folosit` |
| login | 200, token de 43 de caractere, `expiresAt` peste 7 zile |
| `GET /api/notifications` fără token | 401, `{"status":401,"message":"Trebuie să fii autentificat"}` |
| logout | 204 |
| același token după logout | 401 |
| parolă de 5 caractere | 400 |
| JSON stricat | 400, `Corpul cererii nu e JSON valid` |

### Testele

- `TokenServiceTest`: forma token-ului, expirarea, token-ul expirat șters,
  token-ul gol sau necunoscut respins, logout-ul.
- `AuthServiceTest`: emailul normalizat, parola salvată ca hash, emailul folosit,
  limita de 72 de octeți la cont nou și la login, același 401 pentru email și
  parolă greșită.

Ambele folosesc un ceas fix, `Clock.fixed(...)`, ca expirarea să se poată
verifica exact. De aceea serviciile primesc `Clock` în constructor și nu cheamă
`LocalDateTime.now()` fără el.
