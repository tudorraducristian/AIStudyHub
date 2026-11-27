# Live pe web

Cum ajunge pe ecran „documentul e gata” fără refresh.

## Pe înțeles

**Analogia: centralista.** `ws.js` e centralista unei clădiri. Ține deschisă o
singură linie cu serverul. Când serverul sună („documentul 12 e gata”),
centralista anunță pe toți cei care au cerut să fie anunțați: clopoțelul, pagina
cursului, pagina documentului.

Fiecare birou ascultă tot, dar reacționează doar la ce îl privește. Pagina
cursului SCD nu face nimic când e gata un document din alt curs.

**Cât de greu e de explicat:** mediu.

## Tehnic

### Legătura cu serverul

Serverul are `NotificationSocketHandler` pe `/ws` (faza 1). Web-ul se conectează
o singură dată, după login sau după refresh:

```js
new WebSocket('ws://localhost:8083/ws?token=' + token)
```

Fiecare mesaj e un `SocketEvent`, adică un JSON cu `type`, `notificationId`,
`message`, `data` și `createdAt`. `ws.js` îl citește și îl dă tuturor abonaților.

### Abonarea, în `mounted` și `unmounted`

```js
mounted () {
  this.unsubscribe = ws.subscribe(event => { ... })
},
unmounted () {
  this.unsubscribe()
}
```

`subscribe` întoarce funcția de dezabonare. Fără `unmounted`, o pagină închisă ar
rămâne abonată ca un „abonat mort”: la fiecare eveniment ar face cereri pentru o
pagină pe care nu o mai vede nimeni.

### Filtrarea după `data`

```js
const mine = (event.type === 'DOCUMENT_READY' || event.type === 'DOCUMENT_FAILED') &&
  event.data?.courseId === this.courseId
```

Serverul trimite toate evenimentele utilizatorului pe aceeași linie. Fiecare
componentă verifică `data`: pagina cursului ascultă de `courseId`, iar pagina
documentului, de `documentId`.

### Clopoțelul

`NotificationBell` cere la pornire numărul notificărilor necitite. Apoi crește
cu 1 la orice eveniment care are `notificationId`, adică la cele salvate ca
notificare. Când pagina de notificări marchează ceva citit, trimite evenimentul
local `NOTIFICATIONS_CHANGED`, iar clopoțelul se reîncarcă.

### Reconectarea și de ce se oprește (D50)

Dacă linia se închide, de exemplu fiindcă serverul s-a oprit, `ws.js` încearcă
din nou la 3 secunde. După 5 încercări eșuate la rând renunță și scrie în
Console: „Conexiunea live s-a oprit după 5 încercări”. Fără limită, browserul ar
bate la ușa serverului oprit la nesfârșit.

### Ce s-a pierdut cât linia a fost închisă

Cât timp linia e închisă, de exemplu după un refresh sau după ce serverul a
repornit, evenimentele trimise în acel timp se pierd. De aceea, la fiecare
deschidere, `ws.js` trimite local `SOCKET_OPEN`, iar paginile cu stări care se
schimbă își cer datele din nou. Altfel, un document terminat chiar în acea clipă
ar rămâne „Se procesează” pe ecran.

### Upload-ul, pe pagina cursului

1. `v-file-input` alege fișierul. Două verificări pe client, fără nicio cerere:
   extensia `.pdf` și maximum 20 MB.
2. `uploadDocument` trimite `multipart/form-data`, iar serverul răspunde cu 202.
3. Documentul apare imediat în tabel, „Se procesează”.
4. Serverul extrage textul în fundal și trimite `DOCUMENT_READY`.
5. Pagina primește evenimentul, vede că e cursul ei și cere lista din nou:
   „Gata”, cu numărul de pagini.

### Ce s-a văzut, pe 9 noiembrie, în Chrome

| Pasul | Rezultatul |
|---|---|
| upload `text.pdf` | „Se procesează”, apoi „Gata”, 1 pagină, fără refresh; clopoțelul 0 → 1 |
| upload PDF-ul scanat | „Eșuat”, cu „PDF-ul pare scanat” |
| un `.txt` | „Alege un fișier PDF.”, fără nicio cerere de upload |
| filtrul „Eșuat” | rămâne doar PDF-ul scanat |
| pagina altui curs, upload în primul | niciun `GET /documents` nou; clopoțelul crește |
| serverul oprit | reîncercări, apoi „Conexiunea live s-a oprit după 5 încercări” |

## Drumul unei întrebări în chat

Întrebarea și răspunsul merg pe drumuri diferite:

```
Browser                                   Server
  │  POST /conversations/4/messages  ───►  salvează întrebarea (USER)
  │  ◄───  202, mesajul întrebării          pornește ChatWorker în fundal
  │  afișează întrebarea, „AI-ul scrie…”
  │                                        ChatWorker: AI-ul răspunde, salvează (AI)
  │  ◄───  WebSocket: CHAT_REPLY, cu conversationId 4 și mesajul întreg
  │  afișează răspunsul, scoate „AI-ul scrie…”
```

- **Întrebarea pleacă pe REST** și primește imediat 202. Interfața nu așteaptă
  AI-ul, care la faza 4 poate dura zeci de secunde.
- **Răspunsul vine pe WebSocket**, ca `CHAT_REPLY`, cu tot mesajul în `data`.
  `ChatTab` îl adaugă doar dacă `data.conversationId` e conversația deschisă.
- **Dacă ai trecut pe altă conversație** între timp, răspunsul nu apare acolo. E
  salvat pe server, deci îl vezi când revii.
- **`CHAT_FAILED`** scoate „AI-ul scrie…” și arată „AI-ul n-a răspuns, scrie din
  nou.”.
- „Trimite” e inactiv cât AI-ul scrie, ca întrebările să nu se amestece.

Pe 9 noiembrie, în Chrome: întrebarea a apărut imediat, apoi „AI-ul scrie…”, apoi
răspunsul. Trimisă dintr-o conversație și schimbată imediat pe alta, a doua
conversație a rămas cu 0 mesaje, iar prima avea răspunsul la revenire.
