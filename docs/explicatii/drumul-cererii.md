# Drumul unei cereri

Ce se întâmplă cu o cerere de la client până la MySQL și înapoi. E tiparul 1,
CRUD-ul, pe exemplul cursurilor. Tiparul se repetă la documente, notificări,
conversații și quiz-uri.

## Pe înțeles

**Analogia: ghișeul.** Fiecare cerere trece prin aceleași patru camere, mereu în
aceeași ordine:

1. **Portarul verifică legitimația.** E `AuthInterceptor`: fără token valid, nu
   intri.
2. **Funcționarul primește cererea.** E controller-ul: verifică dacă formularul
   e completat corect, apoi îl dă mai departe. Nu ia nicio decizie.
3. **Șeful de birou aplică regulile.** E service-ul: „cursul e al tău?”, „numele
   fără spații la capete”, „data de azi”.
4. **Arhivarul scoate dosarul.** E repository-ul: citește și scrie în MySQL.

La întoarcere, clientul primește o **fișă**, nu dosarul intern. Fișa e DTO-ul.

**Cât de greu e de explicat:** ușor.

## Tehnic

### `POST /api/courses`, pas cu pas

Cererea:

```http
POST /api/courses
Authorization: Bearer <token>
Content-Type: application/json

{ "name": "SCD", "description": "Sisteme" }
```

| Camera | Clasa | Ce face |
|---|---|---|
| 1. portarul | `AuthInterceptor.preHandle` | găsește token-ul și pune `userId` în cerere. Fără token: 401. |
| 2. funcționarul | `CourseController.create` | Spring transformă JSON-ul în `CourseRequest`. `@Valid` verifică adnotările: `name` gol dă 400, `name: Numele e obligatoriu`. Apoi cheamă `courseService.create(userId, request)`. |
| 3. șeful de birou | `CourseService.create` | construiește `Course`: utilizatorul, numele fără spații la capete, descrierea (goală devine `null`) și ora din `Clock`. |
| 4. arhivarul | `CourseRepository.save` | Hibernate scrie `INSERT INTO courses ...`, iar MySQL dă `id`-ul. |
| înapoi | `CourseDto.from` | service-ul face fișa, controller-ul o întoarce, iar `@ResponseStatus(CREATED)` pune 201. |

Răspunsul:

```json
{ "id": 1, "name": "SCD", "description": "Sisteme", "createdAt": "2026-11-09T14:02:10" }
```

### Cine e proprietarul

Fiecare metodă din `CourseService` primește `userId`, luat de portar din token,
nu din cerere. Clientul nu poate spune „sunt utilizatorul 7”.

`getOwned(userId, id)` caută cu `findByIdAndUserId`. Cursul altcuiva nu se
găsește, deci răspunsul e 404, `Cursul nu există`, exact ca la un curs care nu
există. Cu 403, Bob ar afla că id-ul 1 există și e al altcuiva (D26).

### De ce DTO și nu entitatea

`Course` are câmpul `user`, iar `User` are `passwordHash`. Dacă am întoarce
entitatea, JSON-ul ar conține hash-ul parolei. DTO-ul `CourseDto` are doar
`id`, `name`, `description` și `createdAt`: exact ce trebuie pe ecran.

Mai e un motiv: `open-in-view` e oprit (D35), deci după ce service-ul se termină,
legătura cu baza se închide. Fișa se face în service, cât legătura e deschisă.

### Cum se citește o metodă derivată

Spring Data scrie singur interogarea, din numele metodei:

```
findByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(userId, name)
find By | UserId | And | Name Containing IgnoreCase | OrderBy | Name Asc
```

devine

```sql
SELECT * FROM courses
WHERE user_id = ? AND LOWER(name) LIKE LOWER('%' || ? || '%')
ORDER BY name ASC
```

`UserId` înseamnă câmpul `user`, apoi `id`-ul lui. `Containing` pune `%` de o
parte și de alta. `IgnoreCase` face căutarea fără litere mari și mici. Cu
`search` gol, `%%` se potrivește cu orice nume, deci vin toate cursurile.

### Ștergerea

`DELETE /api/courses/{id}` șterge doar rândul cursului. Documentele lui le
șterge MySQL, prin `ON DELETE CASCADE`, pus cu `@OnDelete` pe relația copilului
(D39). Fișierele PDF de pe disc vin la Task 7.

### Ce s-a văzut pe viu, pe 9 noiembrie

Cu Ana și Bob:

| Cererea | Răspunsul |
|---|---|
| Ana: „SCD” și „Baze de date” | 201, 201 |
| `GET /courses?search=scd` | doar „SCD” |
| `GET /courses` | „Baze de date”, „SCD”, în ordinea numelui |
| `PUT` cu descriere nouă | 200 |
| `POST` cu `name` gol | 400, `name: Numele e obligatoriu` |
| Bob: `GET` | `[]`, nu vede cursurile Anei |
| Bob: `PUT` și `DELETE` pe cursul Anei | 404, `Cursul nu există` |
| Ana șterge „Baze de date” | 204 |

### De ce nu are test automat

CRUD-ul nu are logică de verificat: doar mută date între cerere și bază (D18).
Se verifică pe viu și în Postman, cu cererile `[CRUD 1]`–`[CRUD 4]`.

## Cele patru întrebări, pe `PUT /courses/{id}`

Le pune Claude, iar Tudor răspunde:

1. Ce primește endpoint-ul și ce întoarce?
2. Prin ce clase trece cererea, în ordine?
3. Ce se întâmplă dacă Bob schimbă cursul Anei? De unde știe serverul că nu e al
   lui?
4. Ce s-ar strica dacă am întoarce `Course` în loc de `CourseDto`?
