# Query-urile custom

Cele două endpoint-uri care nu se pot face cu o metodă derivată din nume:
progresul pe cursuri și întrebările slabe. E tiparul 5.

## Pe înțeles

**Analogia: catalogul.** La sfârșitul semestrului, dirigintele face media la
fiecare materie: adună notele, le numără și împarte. Și o materie fără nicio
notă apare în catalog, cu rubrica goală.

- `GET /api/progress/courses` e catalogul: pentru fiecare curs, câte quiz-uri ai
  rezolvat și ce procent ai în medie.
- `GET /api/progress/weak-questions` e lista cu „ce trebuie să mai repeți”:
  întrebările la care ai greșit cel mai des.

**Cât de greu e de explicat:** mediu.

## Tehnic

### JPQL față de SQL

Query-urile stau în `ProgressRepository`, cu `@Query`. Sunt scrise în **JPQL**,
nu în SQL:

| SQL | JPQL |
|---|---|
| `FROM courses c` | `from Course c`: entitatea Java |
| `c.user_id` | `c.user.id`: câmpul Java, apoi id-ul lui |
| `a.total_questions` | `a.totalQuestions` |

Hibernate traduce JPQL în SQL-ul bazei de date. De aceea același query merge pe
MySQL, la rulare, și pe H2, în teste (D37). `ProgressRepositoryTest` rulează
query-urile adevărate pe H2, cu date puse de test.

`select new aistudyhub.server.progress.CourseProgressDto(...)` construiește
DTO-ul direct din rezultat. Nu se încarcă entități.

### Progresul pe cursuri: de ce LEFT JOIN

```sql
select new ...CourseProgressDto(c.id, c.name, count(a.id), avg(a.score * 100.0 / a.totalQuestions))
from Course c
    left join Document d on d.course = c
    left join Quiz q on q.document = d
    left join QuizAttempt a on a.quiz = q and a.user.id = :userId
where c.user.id = :userId
group by c.id, c.name
order by c.name
```

- Un **JOIN** obișnuit păstrează doar cursurile care au documente, quiz-uri și
  încercări. Un curs nou, fără nimic, ar dispărea din catalog.
- **LEFT JOIN** păstrează cursul chiar dacă în dreapta nu e nimic. Coloanele din
  dreapta vin `null`.
- `count(a.id)` numără doar încercările care există, deci cursul gol are 0.
  `avg(...)` pe niciun rând dă `null`: interfața arată „—”.
- Condiția `a.user.id = :userId` stă în `on`, nu în `where`. Pusă în `where`, ar
  elimina rândurile cu `a` gol, adică exact cursurile fără încercări.
- `100.0` face împărțirea cu zecimale: `1 * 100.0 / 3` e 33,33, nu 33.

Media se rotunjește la o zecimală în `ProgressService`: 66,6666 devine 66,7.

### Întrebările slabe: GROUP BY și HAVING

```sql
select new ...WeakQuestionDto(q.id, q.text, z.id, z.title, count(aa.id),
       sum(case when aa.correct = false then 1L else 0L end))
from AttemptAnswer aa join aa.question q join q.quiz z join aa.attempt a
where a.user.id = :userId
group by q.id, q.text, z.id, z.title
having sum(case when aa.correct = false then 1L else 0L end) > 0
order by sum(...) desc, q.id
```

- **WHERE** filtrează rândurile **înainte** de grupare: doar răspunsurile tale.
- **GROUP BY** strânge răspunsurile pe întrebare: toate răspunsurile la
  întrebarea 7 devin un singur rând.
- `count` și `sum(case ...)` calculează pe fiecare grup: de câte ori ai răspuns
  și de câte ori ai greșit.
- **HAVING** filtrează grupurile **după** grupare: doar întrebările cu cel puțin
  o greșeală. Condiția nu se poate pune în `where`, pentru că acolo suma încă
  nu există.
- `Pageable` (`PageRequest.of(0, limit)`) pune `LIMIT`, între 1 și 50.

### Unde se vede în Postman că sunt custom

Cererile `[complex 6, custom] Progres pe curs` și `[complex 7, custom] Întrebări
slabe`. Marcajul „custom” arată profesorului care endpoint-uri au query scris de
mână (spec §5.5).

### Testele

- `ProgressRepositoryTest`, pe H2: un curs fără încercări apare cu 0 și `null`;
  cursul altui utilizator nu apare; întrebările slabe vin în ordinea greșelilor,
  iar cea fără greșeli lipsește; limita se respectă.
- `ProgressServiceTest`: rotunjirea și limita 1–50.
