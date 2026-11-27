// Sesiunea: token-ul si numele afisat, tinute in localStorage, ca sa supravietuiasca unui refresh.
const TOKEN_KEY = 'aistudyhub.token'
const NAME_KEY = 'aistudyhub.displayName'

export function getToken () {
  return localStorage.getItem(TOKEN_KEY)
}

export function getDisplayName () {
  return localStorage.getItem(NAME_KEY)
}

export function saveSession ({ token, displayName }) {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(NAME_KEY, displayName)
}

export function clearSession () {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(NAME_KEY)
}
