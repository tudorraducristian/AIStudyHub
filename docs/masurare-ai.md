# Măsurarea modelelor AI

Rezultatele `OllamaBenchmarkTest` (D64), pe laptopul lui Tudor: Intel i7-1355U, 32 GB RAM,
fără placă video NVIDIA, deci modelele rulează pe procesor. Timpii sînt de la cerere la
răspuns, în secunde. „Valide” înseamnă quiz-uri de 5 întrebări care trec de `QuizValidator`
din prima, fără reîncercare. Pragurile (D63): quiz valid în cel puțin 4 din 5, quiz în cel
mult 90 s, rezumat în cel mult 60 s.

| Model | PDF | Caractere trimise / total | Max prompt_eval_count | num_ctx | Rezumat (s) | Quiz mediu (s) | Valide din 5 | Chat (s) |
|---|---|---|---|---|---|---|---|---|
| gemma3:1b | abs-manual-en | 11997 / 14132 | 2686 | 8192 | 50 | 37 | 5 | 42 |
| gemma3:1b | eahp-laborator1-ro | 11990 / 17678 | 3891 | 8192 | 210 | 44 | 5 | 62 |
| gemma3:1b | ii-lab1-console-ro | 11991 / 28892 | 2666 | 8192 | 295 | 33 | 5 | 41 |
| gemma3:4b | abs-manual-en | 11997 / 14132 | 2698 | 8192 | 99 | 118 | 5 | 86 |
| gemma3:4b | eahp-laborator1-ro | 11990 / 17678 | 3903 | 8192 | 146 | 137 | 5 | 119 |
| gemma3:4b | ii-lab1-console-ro | 11991 / 28892 | 2678 | 8192 | 102 | 131 | 5 | 83 |
| gemma3:1b | abs-manual-en | 7995 / 14132 | 1798 | 8192 | 28 | 33 | 5 | 27 |
| gemma3:1b | eahp-laborator1-ro | 7997 / 17678 | 2752 | 8192 | 282 | 44 | 5 | 41 |
| gemma3:1b | ii-lab1-console-ro | 7994 / 28892 | 1747 | 8192 | 68 | 36 | 5 | 28 |
| gemma3:4b | abs-manual-en | 7995 / 14132 | 1810 | 8192 | 33 | 101 | 5 | 63 |
| gemma3:4b | eahp-laborator1-ro | 7997 / 17678 | 2764 | 8192 | 148 | 147 | 5 | 85 |
| gemma3:4b | ii-lab1-console-ro | 7994 / 28892 | 1759 | 8192 | 53 | 94 | 5 | 49 |

Primele trei rânduri pe model sînt cu limita de 12.000 de caractere, următoarele cu
8.000. Textele generate nu sînt în repo: vin din cursuri ale profesorilor, care nu se publică.

## Ce s-a văzut

- **`gemma3:4b`:** rezumate bune, 5–8 idei pe document, în limba documentului (română la
  cursurile în română, engleză la manualul ABS). Toate cele 30 de quiz-uri, valide din
  prima. Chat-ul răspunde la obiect, în română. Timpii depășesc însă pragurile din D63:
  rezumatul 33–148 s, iar quiz-ul 94–147 s în medie, cu 8.000 de caractere.
- **`gemma3:1b`:** quiz-uri rapide (~35 s) și valide în toate cele 30 de încercări, dar
  rezumatele sînt inutilizabile. La două din trei documente în română copiază textul în loc
  să-l rezume (10.000–17.000 de caractere de „rezumat”). La manualul în engleză răspunde
  cu „Here's a summary…”.
- **Timpul quiz-ului vine din scris, nu din citit.** Cu 8.000 de caractere în loc de
  12.000, rezumatul s-a scurtat mult la două documente (99 → 33 s, 102 → 53 s), dar quiz-ul
  doar puțin: 5 întrebări cu variante și explicații înseamnă ~700 de tokeni scriși, la ~7
  tokeni pe secundă pe procesor.
- **Primul quiz pe un document e cel mai lent** (până la 222 s), fiindcă atunci modelul
  citește documentul. Următoarele refolosesc citirea, din memoria Ollama.
- **Contextul (D66):** cel mai mare `prompt_eval_count` a fost 3.903 cu 12.000 de caractere
  și 2.764 cu 8.000. Cu rezerva de 2.048 pentru răspuns, 4.096 nu ajunge, deci `num_ctx`
  rămâne 8.192. Avertismentul de context n-a apărut.

## Decizia, 10 noiembrie 2026

Niciun model nu trece pragurile de timp pe laptop, deci a ales Tudor între timp și
calitate (D63):

1. **Modelul: `gemma3:4b`,** pentru calitatea rezumatelor și a răspunsurilor.
2. **Limita de text: 8.000 de caractere,** pentru rezumate mai rapide.
3. **Limba: limba documentului** (D67, confirmată).

Valorile din `application.properties`: `app.ai.provider=ollama`, `app.ai.model=gemma3:4b`,
`app.ai.max-chars=8000`, `app.ai.num-ctx=8192`, `app.ai.timeout-seconds=300`. Limita de
așteptare a crescut de la 180 la 300 de secunde, fiindcă primul quiz pe un document a
ajuns la 222 de secunde.

## Ce schimb la prompturi (Task 4)

Scrise de Claude, după decizia lui Tudor din 9 noiembrie, pornind de la ce s-a văzut mai sus:

1. **Documentul trece primul,** în același mesaj `system`, identic la rezumat, quiz și chat.
   Ce diferă de la o cerere la alta vine după document, în mesajul `user`. Ollama ține minte
   începutul ultimei cereri, deci un document e citit o singură dată; pe procesor, citirea e
   cea mai mare parte din timp. În măsurare se vedea deja: primul quiz pe un document dura
   până la 222 s, următoarele în jur de 100 s.
2. **Fără introducere și fără încheiere:** `gemma3` începea uneori cu „Okay, here's a summary…”.
   Regula stă acum în partea comună, valabilă pentru toate cererile.
3. **Regulile comune** (doar din document, în limba documentului, „documentul nu conține
   răspunsul” la întrebări din afara lui) stau o singură dată, în partea comună.
| gemma3:4b | abs-manual-en | 7995 / 14132 | 1840 | 8192 | 59 | 103 | 5 | 14 |
| gemma3:4b | eahp-laborator1-ro | 7997 / 17678 | 2794 | 8192 | 128 | 113 | 5 | 16 |
| gemma3:4b | ii-lab1-console-ro | 7994 / 28892 | 1789 | 8192 | 74 | 412 | 5 | 8 |

### Măsurarea cu prompturile noi, `gemma3:4b`, 8.000 de caractere

Ultimele trei rânduri din tabel.

- **Chat-ul a scăzut de la 49–85 s la 8–16 s,** fiindcă documentul era deja citit de la rezumat.
- Quiz-urile: valide 15 din 15, cu media 103 s și 113 s. La `ii-lab1-console-ro`, media de
  412 s e falsă: laptopul a intrat în somn între 16:10 și 16:37, în timpul primului quiz
  (1.709 s). Fără el, media e ~88 s.
- **Regresie:** la manualul în engleză, rezumatul a ieșit în română și începea cu „Iată un
  rezumat…”. Cererea, în română, vine acum după document, iar modelul a urmat limba ei.
  Regula limbii și „începe direct” s-au repetat în cererea de rezumat și de quiz.
  **De măsurat din nou,** pentru `abs` și `console`:
  `./mvnw -q test -Dtest=OllamaBenchmarkTest -Dbenchmark=true -Dbenchmark.model=gemma3:4b -Dbenchmark.maxChars=8000 -Dbenchmark.only=abs,console`
| gemma3:4b | abs-manual-en | 7995 / 14132 | 1840 | 8192 | 106 | 139 | 5 | 13 |
| gemma3:4b | ii-lab1-console-ro | 7994 / 28892 | 1789 | 8192 | 119 | 136 | 5 | 13 |

### Măsurarea a treia, cu regula limbii repetată în cerere

Ultimele două rânduri din tabel. Laptopul a mers pe
baterie, deci timpii sînt mai mari decât în a doua măsurare și nu se compară cu ea.

- **Rezumatul manualului în engleză e reparat:** e în engleză și începe direct cu prima idee.
- Quiz-urile, valide 10 din 10. Chat-ul, 13 s la ambele documente.
- **Regresie nouă:** quiz-ul pe manualul în engleză a ieșit în poloneză. Regula „în limba
  documentului” nu ajunge pentru `gemma3:4b`.
- **Reparația:** serverul ghicește limba documentului (`DocumentLanguage`, după cuvintele uzuale
  și diacritice) și o spune pe nume în prompt: „scrie numai în engleză”. Nu s-a mai măsurat;
  se verifică în browser, la W12.5.
