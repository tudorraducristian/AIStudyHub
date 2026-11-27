// Receptionerul: singurul loc care vorbeste cu serverul. Stie toate adresele si pune token-ul la fiecare cerere.
// Nicio componenta nu importa axios; toate cheama functiile de aici.
import axios from 'axios'
import { API_URL } from './config.js'
import { clearSession, getToken } from './session.js'
import * as ws from './ws.js'
import { router } from './router.js'

const http = axios.create({ baseURL: API_URL })

// La fiecare cerere: Authorization: Bearer <token>, daca exista unul.
http.interceptors.request.use(config => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 401 inseamna ca token-ul a expirat sau a fost sters: sesiunea se inchide si utilizatorul ajunge la login.
// La /auth/login, 401 e doar „parola gresita”, deci ramane pe pagina.
http.interceptors.response.use(
  response => response,
  error => {
    const url = error.config?.url || ''
    if (error.response?.status === 401 && !url.endsWith('/auth/login')) {
      clearSession()
      ws.disconnect()
      if (router.currentRoute.value.path !== '/login') {
        router.push('/login')
      }
    }
    return Promise.reject(error)
  }
)

// Mesajul de aratat utilizatorului: cel trimis de server sau, fara raspuns, „Serverul nu răspunde.”.
export function errorMessage (err) {
  if (!err?.response) {
    return 'Serverul nu răspunde.'
  }
  return err.response.data?.message || `Eroare ${err.response.status}`
}

const data = response => response.data

// Parametrii goi nu se trimit, ca serverul sa-i ignore.
function params (obj) {
  return Object.fromEntries(Object.entries(obj).filter(([, v]) => v !== undefined && v !== null && v !== ''))
}

// Cont
export const register = body => http.post('/auth/register', body).then(data)
export const login = body => http.post('/auth/login', body).then(data)
export const logout = () => http.post('/auth/logout').then(data)

// Cursuri: CRUD 1-4
export const getCourses = search => http.get('/courses', { params: params({ search }) }).then(data)
export const createCourse = body => http.post('/courses', body).then(data)
export const updateCourse = (id, body) => http.put(`/courses/${id}`, body).then(data)
export const deleteCourse = id => http.delete(`/courses/${id}`).then(data)

// Documente: CRUD 5-7 si complex 1
export const getDocuments = ({ courseId, status, search } = {}) =>
  http.get('/documents', { params: params({ courseId, status, search }) }).then(data)
export const getDocument = id => http.get(`/documents/${id}`).then(data)
export const deleteDocument = id => http.delete(`/documents/${id}`).then(data)
export function uploadDocument (courseId, file, title) {
  const form = new FormData()
  form.append('file', file)
  if (title) {
    form.append('title', title)
  }
  return http.post(`/courses/${courseId}/documents`, form).then(data)
}

// Rezumate: CRUD 8 si complex 2
export const getSummaries = documentId => http.get(`/documents/${documentId}/summaries`).then(data)
export const createSummary = documentId => http.post(`/documents/${documentId}/summaries`).then(data)

// Conversatii: CRUD 9-12 si complex 3
export const createConversation = (documentId, title) =>
  http.post(`/documents/${documentId}/conversations`, { title: title || null }).then(data)
export const getConversations = documentId =>
  http.get('/conversations', { params: params({ documentId }) }).then(data)
export const getConversation = id => http.get(`/conversations/${id}`).then(data)
export const deleteConversation = id => http.delete(`/conversations/${id}`).then(data)
export const ask = (conversationId, content) =>
  http.post(`/conversations/${conversationId}/messages`, { content }).then(data)

// Quiz-uri: CRUD 13-15 si complex 4
export const getQuizzes = ({ courseId, documentId, search } = {}) =>
  http.get('/quizzes', { params: params({ courseId, documentId, search }) }).then(data)
export const getQuiz = id => http.get(`/quizzes/${id}`).then(data)
export const deleteQuiz = id => http.delete(`/quizzes/${id}`).then(data)
export const createQuiz = (documentId, { questionCount, title } = {}) =>
  http.post(`/documents/${documentId}/quizzes`, { questionCount, title: title || null }).then(data)

// Incercari: complex 5 si CRUD 16
export const submitAttempt = (quizId, { startedAt, answers }) =>
  http.post(`/quizzes/${quizId}/attempts`, { startedAt, answers }).then(data)
export const getAttempts = quizId => http.get('/attempts', { params: params({ quizId }) }).then(data)

// Notificari: CRUD 17-18
export const getNotifications = unread =>
  http.get('/notifications', { params: params({ unread: unread ? true : undefined }) }).then(data)
export const markNotificationRead = id => http.put(`/notifications/${id}/read`).then(data)

// Progres: complex 6 si 7, cu query custom
export const getCourseProgress = () => http.get('/progress/courses').then(data)
export const getWeakQuestions = limit => http.get('/progress/weak-questions', { params: params({ limit }) }).then(data)
