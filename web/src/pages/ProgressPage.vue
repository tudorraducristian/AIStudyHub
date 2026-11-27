<template>
  <v-container max-width="1000" class="py-8">
    <h1 class="ph-title mb-1">Progresul meu</h1>
    <p class="ph-muted mb-6">Media pe curs, întrebările greșite des și istoricul încercărilor.</p>
    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>

    <v-card class="mb-4">
      <div class="card-head"><PhIcon name="book-open" class="ph-muted" /><h2>Media pe curs</h2></div>
      <p v-if="courses.length === 0" class="ph-muted pa-4 mb-0">Niciun curs încă.</p>
      <v-table v-else density="comfortable" class="table">
        <thead>
          <tr><th>Curs</th><th class="text-right">Încercări</th><th>Media</th></tr>
        </thead>
        <tbody>
          <tr v-for="c in courses" :key="c.courseId">
            <td class="ph-ellipsis course" :title="c.courseName">{{ c.courseName }}</td>
            <td class="text-right ph-mono">{{ c.attemptCount }}</td>
            <td class="average">
              <div v-if="c.averagePercent !== null" class="d-flex align-center ga-3">
                <v-progress-linear :model-value="c.averagePercent" color="primary" bg-color="surface-light" bg-opacity="1"
                                   height="6" rounded />
                <span class="ph-mono pct">{{ c.averagePercent }}%</span>
              </div>
              <span v-else class="ph-muted">—</span>
            </td>
          </tr>
        </tbody>
      </v-table>
    </v-card>

    <v-card class="mb-4">
      <div class="card-head"><PhIcon name="circle-alert" class="ph-muted" /><h2>Întrebările greșite cel mai des</h2></div>
      <p v-if="weak.length === 0" class="ph-muted pa-4 mb-0">Nicio întrebare greșită încă.</p>
      <div v-for="w in weak" v-else :key="w.questionId" class="ph-row">
        <div class="flex-1-1 min-w-0">
          <div class="weak-text">{{ w.questionText }}</div>
          <div class="ph-muted small">{{ w.quizTitle }} · greșită de <span class="ph-mono">{{ w.timesWrong }}</span> ori din <span class="ph-mono">{{ w.timesAnswered }}</span></div>
        </div>
      </div>
    </v-card>

    <v-card>
      <div class="card-head"><PhIcon name="chart-column" class="ph-muted" /><h2>Istoricul</h2></div>
      <p v-if="attempts.length === 0" class="ph-muted pa-4 mb-0">Nicio încercare încă.</p>
      <template v-else>
        <div class="px-4 pt-2">
          <v-sparkline :model-value="history" :min="0" :max="100" color="#09090B" line-width="2" padding="8"
                       height="60" smooth auto-draw />
        </div>
        <v-table density="comfortable" class="table">
          <thead>
            <tr><th>Quiz</th><th class="text-right">Scor</th><th class="text-right">Procent</th><th>Data</th></tr>
          </thead>
          <tbody>
            <tr v-for="a in attempts" :key="a.id">
              <td class="ph-ellipsis course" :title="a.quizTitle">{{ a.quizTitle }}</td>
              <td class="text-right ph-mono">{{ a.score }} din {{ a.totalQuestions }}</td>
              <td class="text-right ph-mono">{{ percent(a) }}%</td>
              <td class="ph-mono ph-muted">{{ formatDate(a.finishedAt) }}</td>
            </tr>
          </tbody>
        </v-table>
      </template>
    </v-card>
  </v-container>
</template>

<script>
import { errorMessage, getAttempts, getCourseProgress, getWeakQuestions } from '../api.js'
import PhIcon from '../components/PhIcon.vue'
import { formatDate } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

// Trei liste pe aceeasi pagina, din cele doua query-uri custom si din istoric.
// La ATTEMPT_GRADED se reincarca toate trei: demo-ul din spec §14, pasul 5.
export default {
  name: 'ProgressPage',
  components: { PhIcon },
  data () {
    return { courses: [], weak: [], attempts: [], error: '', unsubscribe: null }
  },
  computed: {
    // getAttempts da cele mai noi intai; graficul merge de la cea mai veche la cea mai noua.
    history () {
      return [...this.attempts].reverse().map(a => this.percent(a))
    }
  },
  mounted () {
    setCrumbs([{ label: 'Progres' }])
    this.load()
    this.unsubscribe = ws.subscribe(event => {
      if (event.type === 'ATTEMPT_GRADED' || event.type === 'SOCKET_OPEN') {
        this.load()
      }
    })
  },
  unmounted () {
    this.unsubscribe()
  },
  methods: {
    formatDate,
    percent (attempt) {
      return Math.round(attempt.score * 100 / attempt.totalQuestions)
    },
    async load () {
      this.error = ''
      try {
        const [courses, weak, attempts] = await Promise.all([getCourseProgress(), getWeakQuestions(10), getAttempts()])
        this.courses = courses
        this.weak = weak
        this.attempts = attempts
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.card-head { display: flex; align-items: center; gap: 8px; padding: 14px 16px; border-bottom: 1px solid var(--ph-border); }
.card-head h2 { font-size: 14px; font-weight: 600; }
.table { background: transparent; }
.table :deep(th) { font-size: 12px !important; font-weight: 500 !important; color: var(--ph-muted) !important; }
.course { max-width: 320px; }
.average { min-width: 200px; }
.pct { width: 40px; font-size: 12.5px; text-align: right; }
.weak-text { font-size: 14px; font-weight: 500; }
.small { font-size: 12.5px; margin-top: 2px; }
.min-w-0 { min-width: 0; }
</style>
