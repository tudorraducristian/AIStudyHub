# Notarea

Ce se întâmplă când studentul trimite răspunsurile la un quiz. E tiparul 4.

## Pe înțeles

**Analogia: profesorul care corectează cu baremul.**

1. Elevul rezolvă lucrarea fără barem. Ăsta e `GET /quizzes/{id}`, care nu are
   răspunsurile corecte.
2. Predă lucrarea: `POST /quizzes/{id}/attempts`.
3. Profesorul corectează cu baremul și pune nota. Ăsta e `Grader`.
4. Lucrarea corectată intră în catalog, cu nota și cu fiecare răspuns. Asta e
   tranzacția.
5. Abia acum elevul vede baremul: ce a ales, ce era corect și de ce.
6. Părinții primesc un mesaj: „Quiz: Curs 3, 4 din 5”. Asta e notificarea, care
   pleacă după ce nota e în catalog.

**Cât de greu e de explicat:** mediu.

## Tehnic

### `Grader`: logică pură

`Grader.grade(questions, answers, now)` nu știe de bază de date, de HTTP sau de
Spring. Primește întrebările și răspunsurile și întoarce nota. De aceea
`GraderTest` construiește obiecte simple și verifică rezultatul, fără mock-uri.

Verificările, în ordine:

1. un răspuns la o întrebare care nu e în quiz: 400, „Întrebarea 99 nu e în
   quiz”;
2. două răspunsuri la aceeași întrebare: 400;
3. o variantă alta decât A–D: 400. `"b"` e acceptat și devine `"B"`;
4. o întrebare fără răspuns: 400, „Răspunde la toate întrebările”.

`answeredAt` lipsă sau din viitor devine ora serverului. Ceasul telefonului
poate fi greșit.

### De ce tranzacția și de ce notificarea după ea

`AttemptService.submit` salvează încercarea și cele N răspunsuri prin
`transactionTemplate.execute(...)`: ori toate, ori nimic. O încercare fără
răspunsuri ar strica progresul și întrebările slabe.

Notificarea `ATTEMPT_GRADED` pleacă **după** ce tranzacția s-a încheiat (D40).
Clientul care o primește și cere imediat istoricul găsește încercarea în bază.
Dacă ar pleca dinăuntrul tranzacției, clientul ar putea cere istoricul înainte
de commit și n-ar vedea nimic.

Aici se folosește `TransactionTemplate`, nu `@Transactional`. Tranzacția
acoperă doar salvarea, iar notificarea rămâne clar în afara ei, în aceeași
metodă.

### Ce primește clientul după predare

`AttemptResultDto`: nota, totalul și, pentru fiecare întrebare, varianta aleasă,
varianta corectă, dacă a fost corect și explicația. Baremul apare doar aici
(D17).

### Ștergerea în cascadă (D39)

Un quiz are întrebări, încercări, iar încercările au răspunsuri. Un răspuns
indică și spre încercare, și spre întrebare.

Ștergerea o face MySQL. Fiecare relație copil → părinte are
`@OnDelete(action = CASCADE)`, iar Hibernate pune în schemă
`FOREIGN KEY ... ON DELETE CASCADE`. La `DELETE FROM quizzes WHERE id = 4`,
MySQL șterge singur întrebările și încercările, iar odată cu ele răspunsurile.
Ordinea nu mai depinde de cod.

`CascadeDeletionTest` verifică asta pe H2: șterge un quiz cu încercări și
numără ce a rămas. Șterge și un curs întreg, iar notificările rămân, fiindcă
sunt doar text.

### Ce s-a văzut pe viu, pe 9 noiembrie

| Cererea | Rezultatul |
|---|---|
| încercare cu 4 răspunsuri bune din 6 | 201, scor 4 din 6, cu baremul; pe WebSocket `ATTEMPT_GRADED`, „Quiz: text, 4 din 6” |
| un răspuns lipsă | 400, `Răspunde la toate întrebările` |
| quiz-ul `FAILED` | 409, `Quiz-ul nu e încă gata` |
| Bob trimite la quiz-ul Anei | 404 |
| `GET /attempts` | încercarea, cu titlul quiz-ului |
| `DELETE /quizzes/4` | 204; în `attempt_answers` nu mai e niciun rând al încercării |
