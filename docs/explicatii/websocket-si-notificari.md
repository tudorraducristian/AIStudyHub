# WebSocket-ul și notificările

Cum anunță serverul clientul, fără să fie întrebat: „PDF-ul tău e gata”, „quiz-ul
e gata”. E mecanismul de server activ cerut de profesor.

## Pe înțeles

**Analogia: scrisoarea față de apelul telefonic.**

- **REST e scrisoarea.** Clientul scrie o întrebare, serverul răspunde, și gata.
  Serverul nu poate scrie primul: nu are cui.
- **WebSocket-ul e un apel ținut deschis.** Clientul sună o dată, iar linia
  rămâne deschisă. Când un PDF e gata, serverul vorbește pe linie, fără să
  aștepte o întrebare.

E același lucru ca `ServerSimplu` din laborator: un socket deschis între client
și server. Diferența e doar începutul. WebSocket-ul pornește ca o cerere HTTP
care spune „hai să trecem pe socket” (`Upgrade: websocket`), iar serverul
răspunde `101 Switching Protocols`.

**Cât de greu e de explicat:** mediu.

## Tehnic

### Conectarea și token-ul

Clientul se conectează la `ws://localhost:8083/ws?token=<token>`. Token-ul stă
în adresă, nu în header: browserul nu poate pune `Authorization` la un
WebSocket.

`TokenHandshakeInterceptor.beforeHandshake` e paznicul de la intrare, ca
`AuthInterceptor` la REST:

1. scoate `token` din adresă;
2. îl verifică cu `TokenService.findUserId`, aceeași metodă ca la REST;
3. fără token valid, răspunde cu 401 și refuză conexiunea;
4. altfel pune `userId` în atributele conexiunii, de unde îl ia handler-ul.

`WebSocketConfig` mai acceptă doar originea web-ului, `http://localhost:5173`. O
pagină de pe alt site primește 403, chiar dacă ar avea un token furat.

### Harta conexiunilor

`SocketRegistry` ține o hartă `userId → conexiuni`:

```
5 → { "a1b2": conexiunea din browser, "c3d4": conexiunea de pe telefon }
6 → { "e5f6": conexiunea din browser }
```

Un utilizator poate fi conectat de pe web și de pe telefon deodată, iar
`send(5, json)` trimite pe amândouă.

- `NotificationSocketHandler.afterConnectionEstablished` adaugă conexiunea.
- `afterConnectionClosed` o scoate.
- Dacă o trimitere dă eroare, de exemplu telefonul și-a pierdut rețeaua fără să
  închidă frumos, conexiunea iese din hartă, iar celelalte primesc mai departe.

Harta e `ConcurrentHashMap`, fiindcă o folosesc mai multe fire deodată: firele
Tomcat la conectare și deconectare, firele din fundal la trimitere.

### De ce decoratorul

O conexiune WebSocket nu suportă două trimiteri simultane: dacă două fire scriu
deodată, Tomcat aruncă o eroare. La noi, cele 2 fire din fundal pot termina în
același timp, de exemplu un rezumat și un quiz pentru același utilizator.

De aceea fiecare conexiune e învelită în `ConcurrentWebSocketSessionDecorator`.
Decoratorul pune trimiterile la rând: dacă cineva trimite deja, mesajul așteaptă
în coadă. Limitele sunt 5 secunde și 64 KB. Un client care nu mai citește nu
blochează firele serverului.

### Forma unui mesaj

`NotificationService.notify(userId, type, message, data)`:

1. salvează notificarea în `notifications`, dacă tipul e unul care merită
   clopoțelul. `CHAT_REPLY` și `CHAT_FAILED` nu se salvează: răspunsul e deja în
   `chat_messages` (D28);
2. construiește un `SocketEvent`;
3. îl scrie ca JSON;
4. îl trimite prin `SocketRegistry.send`.

```json
{
  "type": "QUIZ_READY",
  "notificationId": 41,
  "message": "Quiz-ul „Quiz: Curs 3” e gata.",
  "data": { "documentId": 12, "quizId": 7 },
  "createdAt": "2026-11-05T14:32:10"
}
```

`type` îi spune clientului ce s-a întâmplat. `data` are id-urile de care are
nevoie, ca să reîncarce ce trebuie. `notificationId` e `null` la chat.

Direcția e doar server → client. Ce trimite clientul pe linie se ignoră.

### Ce s-a văzut pe viu, pe 9 noiembrie

| Conectarea | Răspunsul |
|---|---|
| `/ws` fără token | 401 |
| `/ws?token=rau` | 401 |
| `/ws?token=<token valid>` | `101 Switching Protocols` |
| token valid, `Origin: http://rau.ro` | 403 |
| token valid, `Origin: http://localhost:5173` | `101 Switching Protocols` |

Mesajele adevărate apar de la Task 6, când procesarea unui PDF trimite
`DOCUMENT_READY`.

### Testele

- `SocketRegistryTest`: ambele conexiuni ale unui utilizator primesc, alt
  utilizator nu, conexiunea moartă iese din hartă și celelalte primesc mai
  departe.
- `TokenHandshakeInterceptorTest`: token-ul valid pune `userId`, cel lipsă sau
  greșit dă 401.
- `NotificationServiceTest`: `QUIZ_READY` se salvează și pleacă cu id-ul lui,
  `CHAT_REPLY` pleacă fără să se salveze.
