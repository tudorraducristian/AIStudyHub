<template>
  <aside class="actions" aria-label="Acțiuni și scor">
    <v-card class="pa-4">
      <div class="ph-label mb-3">Acțiuni</div>
      <v-btn color="primary" block class="action" :disabled="!ready" @click="$emit('quiz')">
        <PhIcon name="list-checks" class="mr-2" />Generează quiz<v-spacer /><PhIcon name="arrow-up-right" class="arrow" />
      </v-btn>
      <v-btn variant="outlined" block class="action mt-2" :disabled="!ready" @click="$emit('chat')">
        <PhIcon name="message-circle" class="mr-2" />Întreabă documentul<v-spacer /><PhIcon name="arrow-up-right" class="arrow" />
      </v-btn>
    </v-card>

    <v-card class="pa-4">
      <div class="ph-label mb-2">Scorul tău la curs</div>
      <template v-if="score">
        <div class="big ph-mono">{{ score.averagePercent }}<span>%</span></div>
        <v-progress-linear :model-value="score.averagePercent" color="primary" bg-color="surface-light" bg-opacity="1"
                           height="6" rounded class="mb-2" />
        <div class="ph-muted small">{{ attemptsLabel }}</div>
      </template>
      <p v-else class="ph-muted small mb-0">Niciun quiz rezolvat încă.</p>
    </v-card>
  </aside>
</template>

<script>
import { getCourseProgress } from '../api.js'
import { courseScore } from '../layout.js'
import * as ws from '../ws.js'
import PhIcon from './PhIcon.vue'

// Coloana din dreapta a paginii documentului (spec design §7.2 si §13): actiunile si scorul cursului.
// Scorul vine din GET /progress/courses, care exista deja; se reincarca dupa fiecare quiz corectat.
export default {
  name: 'DocumentActions',
  components: { PhIcon },
  props: {
    courseId: { type: Number, required: true },
    ready: { type: Boolean, default: false }
  },
  emits: ['quiz', 'chat'],
  data () {
    return { progress: [], unsubscribe: null }
  },
  computed: {
    score () {
      return courseScore(this.progress, this.courseId)
    },
    attemptsLabel () {
      const n = this.score.attemptCount
      return n === 1 ? '1 încercare' : `${n} încercări`
    }
  },
  mounted () {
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
    async load () {
      try {
        this.progress = await getCourseProgress()
      } catch {
        // Fara scor, cardul spune ca nu exista inca; pagina isi arata singura erorile.
        this.progress = []
      }
    }
  }
}
</script>

<style scoped>
.actions { display: flex; flex-direction: column; gap: 14px; }
.action { justify-content: flex-start; }
.arrow { opacity: .6; }
.big { font-size: 34px; font-weight: 600; letter-spacing: -0.04em; line-height: 1.1; margin: 2px 0 10px; }
.big span { font-size: 16px; color: var(--ph-muted); margin-left: 2px; }
.small { font-size: 12.5px; }
</style>
