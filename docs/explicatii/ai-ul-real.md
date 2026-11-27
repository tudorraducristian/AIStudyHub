# AI-ul real

Cum vorbește serverul cu modelul local, `gemma3:4b` prin Ollama: ce trimite, de
ce așa, și ce s-a măsurat. Clasa e `OllamaClient`, a doua implementare a
interfeței `AiClient`, lângă `FakeAiClient`.

## Pe înțeles

**Analogia: un meditator cu o masă de lucru de o anumită mărime.**

1. **Masa e contextul.** Pe ea încap regulile, documentul, întrebarea și locul
   pentru răspuns. Ce nu încape **cade pe jos fără să-ți spună**: meditatorul
   răspunde liniștit, dar fără bucata căzută. De aceea nu-l lăsăm pe el să taie.
   Măsurăm noi cât încape și tăiem noi, la vedere: pagina scrie „AI-ul a văzut
   primele X din Y caractere”.
2. **Documentul se pune primul pe masă și rămâne acolo.** Rezumatul, quiz-ul și
   chat-ul încep cu exact același teanc: regulile, apoi documentul. Meditatorul
   îl citește o dată, iar la cererea următoare pe același document doar citește
   ce s-a schimbat la final. Pe laptop, cititul e partea cea mai lungă.
3. **Îi spui limba pe nume.** „Scrie în limba documentului” nu i-a ajuns: la un
   manual în engleză a scris o dată în română, altă dată în poloneză. Acum
   serverul ghicește limba și îi spune „scrie numai în engleză”.
4. **Nu-l crezi pe cuvânt la quiz.** Îi dai un formular de completat (schema
   JSON), iar profesorul (`QuizValidator`) verifică foaia. Dacă e greșită, mai
   primește o șansă.
5. **Fără bibliotecar (fără RAG).** Nu căutăm prin tot cursul paginile potrivite
   pentru fiecare întrebare. Punem pe masă începutul documentului, cât încape.

**Cât de greu e de explicat:** greu. Contextul, schema și RAG-ul sînt idei noi;
restul e un `POST` obișnuit.

## Tehnic

### Cererea

`OllamaClient` folosește `RestClient` și trimite `POST /api/chat` la
`app.ai.ollama-url`, adică `http://localhost:11434`:

```json
{
  "model": "gemma3:4b",
  "messages": [ ... ],
  "stream": false,
  "format": null,
  "options": { "num_ctx": 8192, "temperature": 0.3 },
  "keep_alive": "30m"
}
```

- **`stream: false`:** răspunsul vine întreg, într-un singur JSON. Lucrul se face
  oricum în fundal (`SummaryWorker`, `QuizWorker`, `ChatWorker`), deci nu avem pe
  cine să ținem la curent cuvânt cu cuvânt.
- **`keep_alive: "30m"`:** modelul rămâne încărcat în memorie 30 de minute după
  ultima cerere. Prima cerere după pornire plătește încărcarea; în demo, de aceea
  se cere un rezumat de încălzire cu 2 minute înainte.
- **Timeout:** `app.ai.timeout-seconds=300`. Primul quiz pe un document a ajuns
  la 222 s la măsurare.

### Rolurile mesajelor

| Rolul | Ce conține la noi |
|---|---|
| `system` | regulile comune, apoi documentul, curățat și tăiat. Identic la rezumat, quiz și chat. |
| `user` | sarcina (rezumat sau quiz) ori întrebarea din chat |
| `assistant` | răspunsurile anterioare ale AI-ului, doar în chat |

La chat, între `system` și întrebare intră istoricul conversației, ultimele 10
mesaje (`app.ai.chat-history`), alternând `user` și `assistant`. Modelul nu ține
minte nimic între cereri: „memoria” conversației e chiar lista asta, trimisă de
fiecare dată.

Regulile comune, din `DOCUMENT_PROMPT`:

- doar informații din document;
- numai în limba documentului, spusă pe nume;
- la o întrebare fără răspuns în document, spune clar că documentul nu conține
  răspunsul;
- direct, fără „Iată…” și fără încheiere.

**De ce documentul primul.** Ollama ține minte începutul ultimei cereri. Dacă
cererea nouă începe la fel, refolosește citirea și procesează doar ce e nou. La
măsurare, chat-ul a scăzut de la 49–85 s la 8–16 s după mutarea documentului în
față.

### Contextul: `num_ctx` și `prompt_eval_count`

- **`num_ctx`** e mărimea mesei, în tokeni (un token e cam o silabă sau o bucată
  de cuvânt). Implicit, Ollama folosește o valoare mică. Ce depășește contextul
  e tăiat **fără eroare și fără avertisment**.
- **`prompt_eval_count`** vine înapoi în răspuns: câți tokeni a citit modelul.
  `OllamaClient` îl scrie în log la fiecare cerere și avertizează când atinge
  `num_ctx`.
- **Alegerea (D66):** cel mai mare `prompt_eval_count` măsurat a fost 2.794,
  plus 2.048 pentru răspuns, deci 4.096 nu ajunge, iar 8.192 da.

**Limita de text (D7).** `TextLimiter` taie textul la `app.ai.max-chars=8000`,
cam 4–5 pagini, la ultimul spațiu dinaintea limitei, nu în mijlocul unui cuvânt.
Interfața arată cât s-a văzut, de exemplu 7.997 din 17.678.

**Curățarea.** `compact()` strânge spațiile multiple, rândurile goale în șir și
liniile de tipul `______`. Fără ea, pe PDF-uri reale, `gemma3` copia rândurile
goale până când Ollama oprea cererea cu „token repeat limit reached”.

### `format` cu schemă, plus validarea

La quiz, `format` primește o schemă JSON: un obiect cu `questions`, exact N
elemente (`minItems` = `maxItems` = N), fiecare cu `text`, `optionA`–`optionD`,
`correctOption` din `A`/`B`/`C`/`D` și `explanation`. Ollama constrânge
generarea la forma asta, deci răspunsul se poate citi ca JSON.

Schema garantează **forma**, nu și **conținutul**: un câmp poate veni gol sau
o explicație fără sens. De aceea `QuizValidator` verifică în continuare, iar
`QuizWorker` reîncearcă o dată (vezi `quiz-ul-generat.md`). La rezumat și chat,
`format` e `null`: răspunsul e text liber.

### `temperature`

Cât de „aventuros” alege modelul cuvântul următor: 0 înseamnă mereu cel mai
probabil, valorile mari înseamnă mai multă variație.

| Cererea | `temperature` | De ce |
|---|---|---|
| quiz | 0,2 | trebuie să respecte schema și să nu inventeze |
| rezumat | 0,3 | fidel documentului, dar nu robotic |
| chat | 0,4 | ceva mai natural în conversație |

### Limba: `DocumentLanguage`

Ghicește româna sau engleza după cuvintele uzuale și diacritice, apoi limba e
spusă pe nume în `system` și repetată în cerere. Povestea, din
`docs/masurare-ai.md`: cererea e în română și vine după document, iar `gemma3`
urma limba cererii sau inventa alta. Verificat în browser pe 11 noiembrie
(W12.5): pe manualul ABS, rezumatul, quiz-ul și chat-ul ies în engleză.

**Limita rămasă:** la întrebarea în română „Ce face sistemul ABS?”, modelul a
înțeles „how to initiate” și a refuzat pe nedrept. În engleză, aceeași întrebare
a primit un răspuns bun. Un model de 4B traduce uneori greșit o întrebare pusă
în altă limbă decât documentul. La prezentare, întrebarea se pune în limba
documentului.

### De ce fără RAG (D7)

**RAG** (Retrieval-Augmented Generation) ar însemna:

1. documentul se taie în bucăți de câteva paragrafe;
2. fiecare bucată trece printr-un **model de embeddings**, care o transformă într-un
   vector de numere ce surprinde sensul;
3. vectorii stau într-o **bază vectorială**;
4. la fiecare întrebare, întrebarea devine și ea vector, iar baza întoarce
   bucățile cele mai apropiate ca sens;
5. doar acele bucăți intră în prompt.

**Ce ar aduce:** AI-ul ar putea răspunde și din pagina 40, nu doar din primele
4–5 pagini.

**De ce nu merită aici:**

- documentele de curs sînt scurte: între 14.000 și 29.000 de caractere la
  măsurare, deci începutul acoperă o bună parte din ele;
- rezumatul și quiz-ul vor documentul întreg, nu „bucățile relevante”; RAG-ul
  ajută doar la chat;
- încă un model, încă o bază și încă un pas de procesare la upload, pe un laptop
  fără placă video;
- un strat în plus de explicat, fără câștig vizibil în demo.

Ar merita la cursuri de sute de pagini sau la întrebări peste toate cursurile
odată.

### Cifrele

Din `docs/masurare-ai.md`, `gemma3:4b`, 8.000 de caractere, pe procesorul
laptopului (i7-1355U, fără placă video):

| Ce | Cât |
|---|---|
| rezumat | 33–148 s |
| quiz de 5 | ~90–150 s; primul pe un document, până la 222 s |
| chat, după ce documentul e citit | 8–16 s |
| quiz-uri valide din prima | toate, în toate măsurătorile |

Pragurile din D63 (quiz în 90 s, rezumat în 60 s) nu le trece niciun model pe
laptop. Tudor a ales calitatea: `gemma3:1b` era mai rapid, dar copia documentul
în loc să-l rezume.

### Când Ollama nu răspunde

Orice problemă de rețea, eroare sau răspuns gol devine `AiException`, cu cauza
în mesaj. Lucrătorii din fundal o prind: rezumatul trece pe `FAILED`, quiz-ul
după a doua încercare, iar chat-ul trimite „AI-ul n-a răspuns, scrie din nou.”.
Serverul nu cade. Verificat pe 11 noiembrie (W12.7–W12.9).

**Priza.** Cu `app.ai.provider=fake` în `application-local.properties`, Spring
alege `FakeAiClient` în locul lui `OllamaClient` (`@ConditionalOnProperty`), iar
restul aplicației nu observă nimic: rezumatul vine în 2 s, marcat „[AI fals]”.
E argumentul de prezentare pentru interfața `AiClient`.
