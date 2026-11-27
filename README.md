# AI Study Hub

Summaries, chat and quizzes from your course PDFs, with an AI model that runs on your own
laptop.

![A PDF is uploaded, the local AI writes its summary, and a quiz made from it is answered: 5 of 5](docs/media/demo.gif)

<sub>Cut from one 6-minute recording; the real waiting times are written over the cuts.</sub>

<table>
<tr>
<td align="center"><h2>55 of 55</h2>quizzes valid on the first try<br><sub>gemma3:4b, 3 PDFs, 3 rounds</sub></td>
<td align="center"><h2>33–148 s</h2>for a summary<br><sub>on a laptop CPU, no GPU</sub></td>
<td align="center"><h2>8–16 s</h2>for a chat answer<br><sub>once the document has been read</sub></td>
</tr>
</table>

Measured on an Intel i7-1355U laptop, no GPU, 10 November 2026.
[Full measurements →](docs/masurare-ai.md) (in Romanian)

## How it works

```mermaid
flowchart LR
    W["Web app<br>Vue 3 + Vuetify"] -- "REST + WebSocket" --> S["Server<br>Spring Boot :8083"]
    A["Android app<br>Java"] -- "REST + WebSocket<br>over Wi-Fi" --> S
    S --> D[("MySQL")]
    S -- "HTTP :11434" --> O["Ollama<br>gemma3:4b, local"]
```

- You upload a PDF to a course. The server extracts its text with PDFBox in the background,
  and the document shows up at once as "processing".
- The model sees the first 8,000 characters of the document; the page says how much of it
  that is. The document always goes first in the prompt, so Ollama reads it only once and
  later questions on it come back in seconds.
- Every quiz the model writes is checked before it is saved: the number of questions, four
  options each, a correct answer among A–D and an explanation. The server also names the
  document's language in the prompt, so summaries and quizzes come back in that language.
- Summaries and quizzes take minutes on a CPU, so they run in the background. When one is
  ready, the server pushes a notification over a WebSocket, to the web app and to the phone.
- Nothing leaves the laptop: no cloud API, no account outside the app.

## Run it

On Windows. You need:

- **JDK 21.** Maven comes with the project, through `server\mvnw.cmd`.
- **MySQL 8,** with a user for the app. The server creates the `bazadate` database and its
  tables on the first start:

  ```sql
  CREATE USER 'tudor'@'localhost' IDENTIFIED BY 'choose-a-password';
  GRANT ALL ON bazadate.* TO 'tudor'@'localhost';
  ```

  Then copy `server\application-local.example.properties` to
  `server\application-local.properties` and put that password in it. The file stays out of
  git.
- **Ollama,** from [ollama.com](https://ollama.com), and the model: `ollama pull gemma3:4b`.
  Without it, set `app.ai.provider=fake` in the local file and the app answers with a
  placeholder AI.
- **Node.js,** then once: `cd web; npm install`.

Then double-click `porneste.cmd`. It checks the three things above, starts the server and
the web app in their own windows and opens http://localhost:5173. Create an account on the
login page. The interface is in Romanian.

**The phone.** Open `android\` in Android Studio and run it on a phone on the same network as
the laptop; the app asks for the laptop's address. Setup, firewall and hotspot:
[docs/ghid-instalare.md](docs/ghid-instalare.md) (in Romanian).

**Tests.** `cd server; .\mvnw.cmd test` (112 tests, with a fake AI) and `cd web; npm test`.

## Results

Two models were measured on three PDFs (two course labs and a manual), at two text limits, with
`OllamaBenchmarkTest`: one summary, five quizzes of five questions and one chat question per
document.

| Model | Summary | Quiz, mean | Valid quizzes | Summaries |
|---|---|---|---|---|
| gemma3:1b | 28–295 s | 33–44 s | 30 of 30 | unusable: it copies the text instead of summarizing it |
| gemma3:4b | 33–148 s | 94–147 s | 30 of 30 | good: 5–8 ideas, in the document's language |

`gemma3:4b` was chosen for the quality of its summaries, with the 8,000-character limit for
speed. Neither model met the time targets set before measuring (a summary within 60 s, a
quiz within 90 s) on a CPU. After the prompts were reorganized, chat answers dropped from
49–85 s to 8–16 s, and 25 more quizzes in two later rounds were all valid.

**Limits.** A question asked in a different language than the document is sometimes
misunderstood. The model sees only the first 8,000 characters of a long document.

## How it was built

I built this project with Claude Code (Anthropic) as a coding partner, for a course project
at the Technical University of Cluj-Napoca.

- I set the goal and made the design decisions, recorded in [docs/design/](docs/design/).
- Claude wrote much of the code and explained each part in
  [docs/explicatii/](docs/explicatii/); I ran it and tested it, on the laptop and on my phone.
- The results above were measured on my laptop, with the real model.

## Built with

Java 21 · Spring Boot · Spring Data JPA · Apache PDFBox · MySQL · Ollama with Gemma 3 ·
Vue 3 · Vuetify · Vite · Lucide icons · Geist font · Android (Java, Retrofit)

## Repository layout

- `server/`: the Spring Boot server: REST API, WebSocket, PDF text extraction, the AI client.
- `web/`: the web app.
- `android/`: the Android app.
- `docs/`: the design, the explanations of each part, the test checklists, the install
  guide and the measurements, in Romanian.
- `porneste.cmd`: checks the setup and starts the server and the web app on Windows.

## License

MIT, see [LICENSE](LICENSE). The Android app includes the Geist font, under the SIL Open
Font License ([android/LICENSE-Geist.txt](android/LICENSE-Geist.txt)), and Lucide icons,
under the ISC License ([android/LICENSE-Lucide.txt](android/LICENSE-Lucide.txt)).
