# Lucrul în fundal

Ce face serverul cu o cerere care durează: upload-ul unui PDF, rezumatul, răspunsul
din chat și quiz-ul. E tiparul 2, cel mai important de înțeles din tot serverul.

## Pe înțeles

**Analogia: chelnerul și bucătarul.**

1. **Chelnerul ia comanda** și îți dă un bon: „comanda 12, în pregătire”. Nu stă
   lângă tine cât se gătește, pleacă la altă masă. Ăsta e controller-ul, care
   răspunde imediat cu 202 și cu documentul în starea `PROCESSING`.
2. **Bucătarul gătește** în bucătărie. Ăsta e `DocumentProcessor`, pe un fir din
   fundal.
3. **Când mâncarea e gata, ești strigat.** Asta e notificarea pe WebSocket:
   `DOCUMENT_READY` sau `DOCUMENT_FAILED`.
4. **Bucătăria are doar 2 bucătari.** Dacă vin 5 comenzi deodată, celelalte
   așteaptă la rând.

E același lucru ca `ServerMultifir` din laborator, care pornea câte un
`TratareClient` pe fir nou pentru fiecare client. Diferența: aici firele sunt
două, pornite o singură dată și refolosite, iar lucrul așteaptă la coadă.

**Cât de greu e de explicat:** greu. Merită timp.

## Tehnic

### Drumul complet al unui upload

| Pasul | Firul | Clasa | Ce se întâmplă |
|---|---|---|---|
| 1 | Tomcat | `AuthInterceptor` | verifică token-ul. |
| 2 | Tomcat | `DocumentController.upload` | primește fișierul și cheamă service-ul. |
| 3 | Tomcat | `DocumentService.upload` | verifică fișierul: nu e gol, începe cu `%PDF-`, titlul are maximum 200 de caractere, cursul e al tău. Salvează PDF-ul ca `uploads/<uuid>.pdf` și rândul cu `PROCESSING`. Metoda se termină, deci rândul e deja în bază. |
| 4 | Tomcat | `DocumentController.upload` | cheamă `documentProcessor.process(id)`. Apelul se întoarce imediat: lucrul a fost doar pus la coadă. |
| 5 | Tomcat | — | răspunde cu **202** și documentul `PROCESSING`. Clientul e liber. |
| 6 | `fundal-1` | `DocumentProcessor.process` | citește rândul din nou, după id. PDFBox scoate textul și numără paginile. |
| 7 | `fundal-1` | același | salvează `READY` cu textul, sau `FAILED` cu motivul. |
| 8 | `fundal-1` | `NotificationService.notify` | salvează notificarea și o trimite pe WebSocket. |

### De ce `@Async` stă în altă clasă

`@Async` funcționează printr-un **intermediar**. Când controller-ul cheamă
`documentProcessor.process(id)`, nu cheamă obiectul `DocumentProcessor` direct, ci
un obiect pus de Spring în fața lui. Intermediarul vede `@Async` și pune lucrul pe
un fir din `taskExecutor`.

Dacă `process` ar sta în `DocumentService` și ar fi chemată din `upload` cu
`this.process(id)`, apelul n-ar trece prin intermediar. Ar rula pe firul Tomcat,
iar clientul ar aștepta, fără niciun avertisment. De aceea bucătarul e o clasă
separată.

### De ce lucrul pornește din controller, după salvare (D40)

Firul din fundal primește doar id-ul și citește rândul din bază. Rândul trebuie
să fie acolo **de-a binelea**, adică salvat definitiv (commit).

Dacă lucrul ar porni din interiorul service-ului, înainte de commit, firul din
fundal ar putea căuta rândul înainte să existe pentru el. Nu l-ar găsi, ar ieși,
iar documentul ar rămâne `PROCESSING` pentru totdeauna.

Așa că service-ul salvează și se termină, iar controller-ul pornește lucrul abia
după aceea.

### De ce orice excepție duce la `FAILED`

Un document care rămâne `PROCESSING` e cea mai proastă stare: interfața ar
arăta „se procesează...” la nesfârșit. Așa că `process` prinde:

- `PdfExtractionException`, cu mesajul pentru utilizator: „PDF-ul pare scanat”,
  „PDF-ul e protejat cu parolă” sau „PDF-ul nu poate fi citit”;
- **orice altă excepție**, scrisă în log, iar utilizatorul vede „Eroare
  neașteptată la procesare”.

În ambele cazuri documentul trece pe `FAILED` și pleacă `DOCUMENT_FAILED`.

Mai sunt două cazuri:

- dacă documentul a fost **șters** cât aștepta la coadă, `findById` nu-l mai
  găsește, iar firul iese fără eroare;
- dacă serverul se oprește în timpul procesării, la pornire `StartupRecovery`
  trece pe `FAILED` tot ce a rămas `PROCESSING` (Task 16).

### PDF-ul

- `PdfTextExtractor` deschide fișierul cu `Loader.loadPDF`, iar
  `PDFTextStripper` scoate textul.
- Sub 100 de caractere de text în tot documentul înseamnă „PDF-ul pare scanat”.
  Un PDF scanat e o poză, deci nu are text, iar OCR nu facem.
- Numele de pe disc e un UUID, iar numele original stă doar în bază. Așa nu se
  suprascriu fișiere cu același nume, iar un nume ca `../../ceva.pdf` nu poate
  ieși din `uploads/`.

### Ce s-a văzut pe viu, pe 9 noiembrie

Cu WebSocket-ul Anei deschis, în cursul „SCD”:

| Upload-ul | Răspunsul | Pe WebSocket | În baza de date |
|---|---|---|---|
| `text.pdf` | 202, `PROCESSING` | `DOCUMENT_READY`, „Documentul „text” e gata.” | `READY`, 1 pagină, 209 caractere |
| `scanat.pdf`, cu titlul „Scanat” | 202, `PROCESSING` | `DOCUMENT_FAILED`, „... PDF-ul pare scanat” | `FAILED`, cu motivul |
| un `.txt` | 400, `Fișierul nu e PDF` | — | — |
| un fișier de 21 MB | 413, `Fișierul depășește 20 MB` | — | — |
| fără `file` | 400, `Lipsește file` | — | — |
| cursul 999 | 404, `Cursul nu există` | — | — |

Cele două notificări au venit în ordinea inversă upload-urilor: PDF-ul gol s-a
terminat primul. Cele două fire au lucrat în paralel.

### Testele

- `PdfTextExtractorTest`: textul și paginile, PDF-ul gol, cel cu parolă, cel
  stricat.
- `DocumentServiceUploadTest`: titlul implicit, fișierul gol, cel care nu e PDF,
  titlul prea lung, cursul altcuiva.
- `DocumentProcessorTest`: `READY` cu notificare, PDF-ul scanat, eroarea
  neașteptată care tot ajunge `FAILED`, documentul șters între timp.
