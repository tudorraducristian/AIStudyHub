// Portarul de la intrare: fara token, orice pagina duce la login.
import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from './session.js'
import LoginPage from './pages/LoginPage.vue'
import CoursesPage from './pages/CoursesPage.vue'
import CoursePage from './pages/CoursePage.vue'
import DocumentPage from './pages/DocumentPage.vue'
import QuizzesPage from './pages/QuizzesPage.vue'
import QuizSolvePage from './pages/QuizSolvePage.vue'
import ProgressPage from './pages/ProgressPage.vue'
import NotificationsPage from './pages/NotificationsPage.vue'

// Cele 8 pagini din spec §7.2. Clopotelul din bara de sus tine de pagina notificarilor.
const routes = [
  { path: '/login', component: LoginPage, meta: { public: true } },
  { path: '/courses', component: CoursesPage },
  { path: '/courses/:id', component: CoursePage },
  { path: '/documents/:id', component: DocumentPage },
  { path: '/quizzes', component: QuizzesPage },
  { path: '/quizzes/:id/solve', component: QuizSolvePage },
  { path: '/progress', component: ProgressPage },
  { path: '/notifications', component: NotificationsPage },
  { path: '/:pathMatch(.*)*', redirect: '/courses' }
]

export const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(to => {
  const loggedIn = Boolean(getToken())
  if (!to.meta.public && !loggedIn) {
    return '/login'
  }
  if (to.path === '/login' && loggedIn) {
    return '/courses'
  }
  return true
})
