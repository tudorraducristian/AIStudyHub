const dateFormat = new Intl.DateTimeFormat('ro-RO', { dateStyle: 'short', timeStyle: 'short' })

// "2026-11-05T14:32:10" -> "05.11.2026, 14:32"
export function formatDate (iso) {
  return iso ? dateFormat.format(new Date(iso)) : ''
}

// Ora locala, fara fus orar, cum o asteapta serverul (LocalDateTime, D51): "2026-11-05T14:32:10".
export function localIso (date) {
  const pad = n => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

const LABELS = { PROCESSING: 'Se procesează', READY: 'Gata', FAILED: 'Eșuat' }

export function statusLabel (status) {
  return LABELS[status] || status
}

// "1 pagină", "5 pagini", "24 de pagini": in romana, de la 20 in sus numarul cere „de”.
export function pagesLabel (n) {
  if (n === 1) {
    return '1 pagină'
  }
  return n % 100 >= 20 || n % 100 === 0 ? `${n} de pagini` : `${n} pagini`
}

// Designul Portelan arata starea cu iconita si text, nu doar cu culoare. Rosul ramane doar pentru "Esuat".
const ICONS = { PROCESSING: 'loader', READY: 'check', FAILED: 'x' }

export function statusMeta (status) {
  return {
    label: statusLabel(status),
    icon: ICONS[status] || null,
    tone: status === 'FAILED' ? 'error' : 'neutral'
  }
}
