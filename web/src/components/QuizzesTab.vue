<template>
  <div>
    <div v-if="!ready" class="ph-empty"><PhIcon name="loader-circle" :size="24" class="ph-spin" />Documentul nu e încă gata.</div>
    <template v-else>
      <v-card class="pa-4 mb-4">
        <v-row density="compact" align="start">
          <v-col cols="12" sm="4" md="3">
            <v-text-field v-model="questionCount" label="Număr de întrebări" type="number" min="3" max="10"
                          hint="între 3 și 10" persistent-hint />
          </v-col>
          <v-col cols="12" sm="8" md="6">
            <v-text-field v-model="title" label="Titlu (opțional)" counter="200" maxlength="200" />
          </v-col>
          <v-col cols="12" md="3">
            <v-btn color="primary" block size="large" :loading="creating" :disabled="creating" @click="generate">
              <PhIcon name="list-checks" class="mr-2" />Generează quiz
            </v-btn>
          </v-col>
        </v-row>
      </v-card>
      <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
      <div v-if="!loading && quizzes.length === 0" class="ph-empty"><PhIcon name="list-checks" :size="24" />Niciun quiz încă.</div>

      <v-card v-if="quizzes.length">
        <div v-for="quiz in quizzes" :key="quiz.id" class="ph-row">
          <span class="ph-tile"><PhIcon name="list-checks" :size="18" /></span>
          <div class="flex-1-1 min-w-0">
            <div class="ph-row-title" :title="quiz.title">{{ quiz.title }}</div>
            <div class="ph-muted meta">
              {{ quiz.questionCount }} întrebări · <span class="ph-mono">{{ formatDate(quiz.createdAt) }}</span>
            </div>
          </div>
          <StatusChip v-if="quiz.status !== 'READY'" :status="quiz.status" />
          <v-btn v-else variant="outlined" size="small" @click="$router.push(`/quizzes/${quiz.id}/solve`)">
            Rezolvă<PhIcon name="arrow-up-right" :size="14" class="ml-1" />
          </v-btn>
          <v-btn icon variant="text" size="small" aria-label="Șterge quiz-ul" title="Șterge quiz-ul" @click="askDelete(quiz)">
            <PhIcon name="trash-2" />
          </v-btn>
        </div>
      </v-card>

      <ConfirmDialog v-model="confirmOpen" title="Ștergi quiz-ul?" :text="confirmText" @confirm="remove" />
    </template>
  </div>
</template>

<script>
import { createQuiz, deleteQuiz, errorMessage, getQuizzes } from '../api.js'
import { formatDate } from '../format.js'
import * as ws from '../ws.js'
import ConfirmDialog from './ConfirmDialog.vue'
import PhIcon from './PhIcon.vue'
import StatusChip from './StatusChip.vue'

// Tab-ul de quiz-uri: formularul de generare plus lista care se schimba live (QUIZ_READY, QUIZ_FAILED).
export default {
  name: 'QuizzesTab',
  components: { ConfirmDialog, PhIcon, StatusChip },
  props: {
    documentId: { type: Number, required: true },
    ready: { type: Boolean, default: false }
  },
  data () {
    return {
      quizzes: [],
      questionCount: 5,
      title: '',
      loading: false,
      creating: false,
      error: '',
      confirmOpen: false,
      toDelete: null,
      unsubscribe: null
    }
  },
  computed: {
    confirmText () {
      return this.toDelete ? `Ștergi quiz-ul „${this.toDelete.title}” cu toate încercările lui?` : ''
    }
  },
  watch: {
    ready (value) {
      if (value) {
        this.load()
      }
    }
  },
  mounted () {
    if (this.ready) {
      this.load()
    }
    this.unsubscribe = ws.subscribe(event => {
      const mine = (event.type === 'QUIZ_READY' || event.type === 'QUIZ_FAILED') &&
        event.data?.documentId === this.documentId
      if (this.ready && (mine || event.type === 'SOCKET_OPEN')) {
        this.load()
      }
    })
  },
  unmounted () {
    this.unsubscribe()
  },
  methods: {
    formatDate,
    async load () {
      this.loading = true
      try {
        this.quizzes = await getQuizzes({ documentId: this.documentId })
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    },
    async generate () {
      if (this.creating) {
        return
      }
      // Verificarea pe client: un numar in afara intervalului nu pleaca deloc la server (spec D16).
      const count = Number(this.questionCount)
      if (!Number.isInteger(count) || count < 3 || count > 10) {
        this.error = 'Quiz-ul are între 3 și 10 întrebări.'
        return
      }
      this.creating = true
      this.error = ''
      try {
        const quiz = await createQuiz(this.documentId, { questionCount: count, title: this.title })
        if (!this.quizzes.some(q => q.id === quiz.id)) {
          this.quizzes.unshift(quiz)
        }
        this.title = ''
        ws.publish({ type: 'QUIZZES_CHANGED' })
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.creating = false
      }
    },
    askDelete (quiz) {
      this.toDelete = quiz
      this.confirmOpen = true
    },
    async remove () {
      try {
        await deleteQuiz(this.toDelete.id)
        await this.load()
        // Numarul de pe tabul Quiz-uri, din pagina documentului, se reincarca.
        ws.publish({ type: 'QUIZZES_CHANGED' })
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.meta { font-size: 12.5px; margin-top: 2px; }
.min-w-0 { min-width: 0; }
</style>
