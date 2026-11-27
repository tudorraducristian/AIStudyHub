// Centralista: tine deschisa linia WebSocket cu serverul si da mai departe fiecare eveniment
// componentelor abonate. Importa doar config.js si session.js, ca sa nu depinda de api.js.
import { WS_URL } from './config.js'
import { getToken } from './session.js'

const RETRY_MS = 3000
const MAX_FAILURES = 5

let socket = null
let stopped = true
let failures = 0
let retryTimer = null
const listeners = new Set()

// Pornita de login sau de main.js, dupa refresh. Contorul de esecuri porneste de la zero.
export function connect () {
  failures = 0
  stopped = false
  open()
}

function open () {
  const token = getToken()
  if (!token || stopped) {
    return
  }
  if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
    return
  }
  clearTimeout(retryTimer)
  const current = new WebSocket(`${WS_URL}?token=${encodeURIComponent(token)}`)
  socket = current
  // Cat linia a fost inchisa (refresh, server repornit), evenimentele s-au pierdut. La fiecare deschidere,
  // paginile primesc SOCKET_OPEN si isi reincarca datele, ca sa nu ramana „Se procesează” la nesfarsit.
  current.onopen = () => {
    failures = 0
    publish({ type: 'SOCKET_OPEN' })
  }
  current.onmessage = message => {
    let event
    try {
      event = JSON.parse(message.data)
    } catch {
      return
    }
    publish(event)
  }
  // Linia s-a inchis: serverul s-a oprit sau reteaua a cazut. Se reincearca la 3 secunde,
  // dar dupa 5 esecuri la rand se renunta, ca browserul sa nu bata la usa la nesfarsit (D50).
  current.onclose = () => {
    if (socket !== current) {
      return
    }
    socket = null
    if (stopped || !getToken()) {
      return
    }
    failures += 1
    if (failures > MAX_FAILURES) {
      console.warn('Conexiunea live s-a oprit după 5 încercări. Dă refresh când serverul merge din nou.')
      return
    }
    retryTimer = setTimeout(open, RETRY_MS)
  }
}

// La iesire sau la 401: linia se inchide si nu se mai reincearca.
export function disconnect () {
  stopped = true
  clearTimeout(retryTimer)
  if (socket) {
    const current = socket
    socket = null
    current.close()
  }
}

// O componenta se aboneaza in mounted si pastreaza functia intoarsa, ca sa se dezaboneze in unmounted.
export function subscribe (fn) {
  listeners.add(fn)
  return () => listeners.delete(fn)
}

// Trimite un eveniment tuturor abonatilor. Il folosesc si componentele, pentru evenimente locale,
// de exemplu NOTIFICATIONS_CHANGED, pe care clopotelul il asculta (D52).
export function publish (event) {
  for (const fn of [...listeners]) {
    try {
      fn(event)
    } catch (err) {
      console.error(err)
    }
  }
}
