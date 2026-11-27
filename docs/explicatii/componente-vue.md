# Componentele Vue

Cum e făcută o pagină de web, pe exemplul `CoursesPage.vue`. E modelul pentru
paginile cu listă și formular: quiz-uri, progres și notificări.

## Pe înțeles

**Analogia: un formular de hârtie cu memorie proprie.**

- **`data()`** e ce scrie pe formular: lista de cursuri, textul din căutare, dacă
  fereastra e deschisă.
- **`methods`** sunt butoanele: „Salvează”, „Șterge”.
- **`template`** e cum arată foaia. Când se schimbă ce scrie pe formular, foaia
  se redesenează singură.

Fiecare componentă are formularul ei. Două pagini nu-și amestecă datele.

**Cât de greu e de explicat:** ușor.

## Tehnic

### Ciclul: `mounted` → cererea → `data` → ecranul

1. Router-ul deschide `/courses` și creează `CoursesPage`.
2. Vue cheamă `data()`: `courses` e `[]`, `loading` e `false`.
3. Componenta apare pe ecran, deocamdată cu lista goală.
4. Vue cheamă `mounted()`, care cheamă `load()`.
5. `load()` pune `loading = true`, iar ecranul arată bara de încărcare.
6. `await getCourses(this.search)` cere lista de la server.
7. Răspunsul ajunge în `this.courses`, iar Vue redesenează lista.

Nimeni nu scrie „redesenează lista”: Vue vede că `courses` s-a schimbat și
actualizează exact bucățile din `template` care îl folosesc. Asta e
**reactivitatea**.

### `v-model`: legătura în ambele sensuri

```html
<v-text-field v-model="form.name" label="Nume" />
```

Ce scrii în câmp ajunge în `this.form.name`. Dacă metoda `openEdit` pune
`this.form.name = course.name`, câmpul arată numele. Un singur loc, două
direcții.

### Props și evenimente, pe `ConfirmDialog`

`ConfirmDialog` e o componentă refolosită pe mai multe pagini. Pagina vorbește
cu ea în două direcții:

- **în jos, prin props:** `modelValue` (deschis sau nu), `title` și `text`;
- **în sus, prin evenimente:** `update:modelValue` la „Renunță”, plus `confirm`
  la „Șterge”.

```html
<ConfirmDialog v-model="confirmOpen" :text="confirmText" @confirm="remove" />
```

`v-model` pe o componentă e prescurtarea pentru `:model-value` plus
`@update:model-value`. Dialogul nu știe ce se șterge. Spune doar „a confirmat”,
iar pagina decide.

### De ce așteptăm 300 ms la căutare

Fără așteptare, „SCD” ar trimite trei cereri: „S”, „SC”, „SCD”. Cu
`setTimeout` de 300 ms, repornit la fiecare tastă, pleacă o singură cerere,
după ce te oprești din scris. Timer-ul se oprește și în `unmounted`, ca să nu
plece o cerere după ce ai părăsit pagina.

### Erorile și butoanele

- Orice eroare de la server apare într-un `v-alert`, cu `errorMessage(err)`. Un
  nume gol arată „name: Numele e obligatoriu”, iar fereastra rămâne deschisă.
- „Salvează” are `:loading` și `:disabled` cât timp cererea e în zbor, deci un
  dublu-click nu creează două cursuri.

### Ce s-a văzut, pe 9 noiembrie, în Chrome

Verificarea W3, făcută automat într-un Chrome fără fereastră:

| Pasul | Rezultatul |
|---|---|
| „SCD” și „Baze de date” | apar în ordinea numelui |
| căutarea „scd” | rămâne doar „SCD” |
| „Editează”, descriere nouă | lista arată descrierea nouă |
| „Salvează” cu numele gol | „name: Numele e obligatoriu”, fereastra rămâne deschisă |
| „Șterge”, apoi „Renunță” | cursul rămâne |
| „Șterge”, apoi „Șterge” | cursul dispare |

## Un formular în două etape: rezolvarea quiz-ului

`QuizSolvePage` are două stări, alese de `result` din `data()`:

1. **`result` e `null`: întrebările.** Fiecare `v-radio-group` scrie în
   `answers[questionId]`, iar alegerea ține și ora, în
   `answeredAt[questionId]`. „Trimite răspunsurile” e activ doar când toate
   întrebările au răspuns (`computed: canSubmit`) și nu e deja o cerere în zbor.
2. **`result` are răspunsul serverului: corectura.** Abia acum apar varianta
   corectă și explicația (D17). Varianta corectă e verde, iar cea aleasă greșit e
   roșie.

**Corpul cererii se construiește din `data()`:**

```js
{
  startedAt: localIso(this.startedAt),
  answers: this.quiz.questions.map(q => ({
    questionId: q.id,
    chosenOption: this.answers[q.id],
    answeredAt: localIso(this.answeredAt[q.id])
  }))
}
```

**De ce `localIso` (D51):** `new Date().toISOString()` dă ora în UTC, cu un `Z`
la final: `2026-11-09T13:30:00.000Z`. Serverul lucrează cu `LocalDateTime`,
adică ora locală fără fus orar. `localIso` trimite `2026-11-09T15:30:00`, deci
ora salvată e cea de pe ceas.

„Rezolvă din nou” golește `answers` și `result` și repornește `startedAt`, deci
a doua trimitere face o încercare nouă.
