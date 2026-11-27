import { ref } from 'vue'

// Calculele scheletului Portelan (bara laterala si bara de sus), fara ecran, ca sa se poata testa in Node.

// Ultimele cursuri create, pentru grupul "Recente" din bara laterala. Copia pastreaza neatinsa lista primita.
export function recentCourses (courses, n = 3) {
  return [...courses]
    .sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)))
    .slice(0, n)
}

// Cautarea din bara laterala duce la pagina Cursuri, cu cautarea dupa nume de acolo.
export function searchRoute (text) {
  const search = (text || '').trim()
  return search ? { path: '/courses', query: { search } } : { path: '/courses' }
}

// Ctrl+K (Cmd+K pe Mac) focuseaza cautarea, dar nu cand scrii deja intr-un camp, de exemplu in chat.
export function isSearchShortcut (e) {
  const tag = e.target?.tagName
  const typing = tag === 'INPUT' || tag === 'TEXTAREA' || Boolean(e.target?.isContentEditable)
  return !typing && Boolean(e.ctrlKey || e.metaKey) && (e.key === 'k' || e.key === 'K')
}

// Scorul cursului pentru cardul de pe pagina documentului, din GET /progress/courses (spec design §13).
// null cand cursul n-are incercari: cardul spune atunci "Niciun quiz rezolvat inca", nu "null%".
export function courseScore (progress, courseId) {
  const row = progress.find(p => p.courseId === courseId)
  if (!row || !row.attemptCount || row.averagePercent === null || row.averagePercent === undefined) {
    return null
  }
  return { averagePercent: row.averagePercent, attemptCount: row.attemptCount }
}

// Firimiturile din bara de sus: fiecare pagina le seteaza cand stie numele cursului sau al documentului.
export const crumbs = ref([])

export function setCrumbs (list) {
  crumbs.value = list
}
