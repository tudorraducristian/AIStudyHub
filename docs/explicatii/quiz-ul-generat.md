# Quiz-ul generat

Cum face serverul un quiz din textul unui PDF. E cel mai greu dintre cele patru
lucruri din fundal: are validare, reîncercare și tranzacție.

## Pe înțeles

**Analogia: un asistent nou care scrie subiecte de examen.** E harnic, dar
uneori greșește: scrie patru subiecte când i-ai cerut cinci, uită o variantă
sau pune răspunsul corect „E”. Așa că:

1. **Profesorul verifică fiecare foaie** înainte s-o pună în dosar. Ăsta e
   `QuizValidator`.
2. **Dacă foaia e greșită, asistentul mai primește o șansă.** Una singură.
3. **Dacă greșește și a doua oară, profesorul renunță** și anunță: „quiz-ul n-a
   putut fi generat”.
4. **Foaia intră în dosar întreagă sau deloc.** Nu rămâne un quiz cu trei
   întrebări din cinci.

**Cât de greu e de explicat:** greu.

## Tehnic

### Drumul

| Pasul | Firul | Ce se întâmplă |
|---|---|---|
| 1 | Tomcat | `POST /api/documents/{id}/quizzes`, cu `questionCount` între 3 și 10 (implicit 5) și `title` opțional. Documentul trebuie să fie `READY`, altfel 409. |
| 2 | Tomcat | `QuizService.create` salvează quiz-ul `PROCESSING`, fără întrebări, și se termină. |
| 3 | Tomcat | controller-ul cheamă `quizWorker.generate(id, n)` și răspunde cu 202. |
| 4 | `fundal-*` | `QuizWorker` taie textul cu `TextLimiter` și îl trimite la `aiClient.generateQuiz`. |
| 5 | `fundal-*` | `QuizValidator` verifică răspunsul AI-ului. |
| 6 | `fundal-*` | `QuizService.completeGeneration` salvează întrebările și pune `READY`, într-o tranzacție. |
| 7 | `fundal-*` | `QUIZ_READY` pe WebSocket. Sau, după două eșecuri, `FAILED` și `QUIZ_FAILED`. |

### De ce nu ne încredem în AI: validatorul

Un model mic, rulat pe laptop, nu respectă mereu cererea. `QuizValidator`
verifică:

- exact câte întrebări s-au cerut;
- fiecare întrebare are text, 4 variante și o explicație, toate nevide;
- răspunsul corect e A, B, C sau D.

Pe drum curăță ce se poate curăța: spațiile de la capete, iar `" b "` devine
`"B"`. Ce nu se poate curăța aruncă `InvalidQuizException`.

### Reîncercarea, o singură dată

`QuizWorker` încearcă de cel mult două ori. Un quiz invalid și o
`AiException`, adică model oprit sau timeout, contează la fel: o încercare
ratată. Mai mult de două n-are rost, fiindcă la faza 4 o generare poate dura
un minut sau două pe laptop.

Orice altă excepție, de exemplu o eroare a bazei de date, duce direct la
`FAILED`. Quiz-ul nu rămâne niciodată `PROCESSING`.

### De ce tranzacția

`completeGeneration` are `@Transactional`. Cele 5 `INSERT`-uri de întrebări și
`UPDATE`-ul la `READY` se fac împreună. Dacă al patrulea `INSERT` cade, se
anulează și primele trei, iar quiz-ul rămâne `PROCESSING`. Apoi worker-ul îl
trece pe `FAILED`.

Fără tranzacție, ar putea rămâne un quiz `READY` cu trei întrebări din cinci.

`@Transactional` merge aici pentru că `completeGeneration` e chemată din altă
clasă, `QuizWorker`, prin intermediarul pus de Spring. E aceeași regulă ca la
`@Async`.

### Baremul nu iese din server (D17)

`GET /api/quizzes/{id}` întoarce întrebările ca `QuestionDto`: `id`, `text` și
cele patru variante. Fără `correctOption` și fără `explanation`. Testul
`QuestionDtoTest` verifică exact lista câmpurilor, așa că un câmp adăugat din
greșeală îl face să pice.

Răspunsul corect apare abia în rezultatul încercării (`notarea.md`).

### Faza 4: se schimbă doar aparatul din priză

`QuizWorker` vorbește cu `AiClient`, nu cu `FakeAiClient`. La faza 4 apare
`OllamaClient`, care implementează aceeași interfață, iar `app.ai.provider=ollama`
o alege pe ea. Validatorul, reîncercarea și tranzacția rămân neschimbate.

### Ce s-a văzut pe viu, pe 9 noiembrie

| Cererea | Rezultatul |
|---|---|
| `text.pdf`, 6 întrebări | 202, apoi `QUIZ_READY`; detaliul are 6 întrebări, fără barem |
| `text.pdf`, fără corp | 202, titlul „Quiz: text”, 5 întrebări |
| PDF-ul cu `EROARE-AI` | 202, apoi `QUIZ_FAILED` |
| 2 sau 11 întrebări | 400, `questionCount: Quiz-ul are între 3 și 10 întrebări` |
| PDF-ul scanat | 409, `Documentul nu e încă gata` |
| Bob cere quiz-ul Anei | 404 |
