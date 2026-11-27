# API-ul și rutarea, pe web

Cum vorbește web-ul cu serverul și cum decide ce pagină arată.

## Pe înțeles

**Analogia: recepționerul și portarul.**

- **`api.js` e recepționerul.** Știe numerele de telefon ale tuturor
  birourilor, adică cele 28 de adrese ale serverului. La fiecare apel își
  prezintă legitimația, adică token-ul. Paginile nu sună niciodată direct; îi
  spun recepționerului ce vor, de exemplu `getCourses()`.
- **Router-ul e portarul de la intrare.** Când vrei să intri pe o pagină, se
  uită dacă ai legitimație. Dacă nu ai, te trimite la ghișeul de login.
- **Dacă legitimația expiră,** recepționerul află primul: serverul îi răspunde
  cu 401. Atunci îți ia legitimația, închide linia live și te duce la login.

**Cât de greu e de explicat:** ușor.

## Tehnic

### `api.js`: o singură instanță Axios

```js
const http = axios.create({ baseURL: API_URL })
```

Toate cererile pleacă de aici, cu adresa din `config.js`. Adresa serverului
apare într-un singur loc. Pentru prezentare, când web-ul și serverul sunt pe
alte mașini, se schimbă doar `VITE_API_URL`.

**Interceptorul de cerere** pune `Authorization: Bearer <token>` la fiecare
cerere. Paginile nu se ocupă de token.

**Interceptorul de răspuns** prinde orice 401:

1. `clearSession()` șterge token-ul din `localStorage`;
2. `ws.disconnect()` închide conexiunea live;
3. `router.push('/login')`.

Excepție face `/auth/login`. Acolo 401 înseamnă doar „parolă greșită”, iar
utilizatorul rămâne pe pagină și vede mesajul.

**`errorMessage(err)`** dă textul de arătat: mesajul serverului, de exemplu
„Cursul nu există”, sau „Serverul nu răspunde.” când nu vine niciun răspuns.

### Unde apar GET, POST, PUT și DELETE („Key Concepts”)

Fiecare funcție din `api.js` e o cerere HTTP către un endpoint REST, cu JSON
la dus și la întors:

| Funcția | Cererea | Ce face |
|---|---|---|
| `getCourses(search)` | `GET /api/courses?search=` | citește |
| `createCourse(body)` | `POST /api/courses`, cu JSON | creează |
| `updateCourse(id, body)` | `PUT /api/courses/{id}`, cu JSON | modifică |
| `deleteCourse(id)` | `DELETE /api/courses/{id}` | șterge |
| `uploadDocument(...)` | `POST` cu `multipart/form-data` | trimite un fișier |

### Router-ul și garda

`router.js` leagă adresele de pagini: `/courses` → `CoursesPage`,
`/documents/:id` → `DocumentPage` și așa mai departe. `:id` e un parametru:
`/documents/12` deschide documentul 12, iar pagina îl citește din
`this.$route.params.id`.

**Garda** (`router.beforeEach`) rulează înainte de fiecare schimbare de pagină:

- fără token, orice pagină în afară de `/login` duce la `/login`;
- cu token, `/login` duce la `/courses`.

Garda verifică doar dacă **există** un token. Dacă token-ul există, dar a
expirat, prima cerere primește 401, iar interceptorul de răspuns face restul.

### Sesiunea

`session.js` ține token-ul și numele în `localStorage`. După un refresh,
utilizatorul e tot logat, iar `main.js` redeschide conexiunea live.

La „Ieșire”, `logout()` șterge token-ul și pe server. Dacă serverul nu
răspunde, ieșirea merge oricum: sesiunea se golește local. Pagina de login
înlocuiește pagina curentă în istoric (`router.replace`), așa că butonul Back
nu te mai duce înăuntru.
