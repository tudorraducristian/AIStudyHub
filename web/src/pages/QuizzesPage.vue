<template>
  <v-container max-width="1000" class="py-8">
    <h1 class="ph-title mb-1">Toate quiz-urile</h1>
    <p class="ph-muted mb-6">Quiz-urile generate din documentele tuturor cursurilor.</p>

    <div class="d-flex flex-wrap ga-3 mb-4">
      <v-select v-model="courseId" :items="courseItems" label="Curs" hide-details class="filter-course" @update:model-value="load" />
      <v-text-field v-model="search" label="Caută după titlu" clearable hide-details class="filter-search" @update:model-value="onSearch">
        <template #prepend-inner><PhIcon name="search" class="ph-muted" /></template>
      </v-text-field>
    </div>

    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
    <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />
    <div v-if="!loading && !error && quizzes.length === 0" class="ph-empty">
      <PhIcon name="list-checks" :size="28" />
      <p>Niciun quiz încă. Generează unul din pagina unui document.</p>
    </div>

    <v-card v-if="quizzes.length">
      <div v-for="quiz in quizzes" :key="quiz.id" class="ph-row">
        <span class="ph-tile"><PhIcon name="list-checks" :size="18" /></span>
        <div class="flex-1-1 min-w-0">
          <div class="ph-row-title" :title="quiz.title">{{ quiz.title }}</div>
          <div class="ph-muted meta ph-ellipsis">
            <router-link :to="`/documents/${quiz.documentId}`" class="doc-link">{{ quiz.documentTitle }}</router-link>
            · {{ quiz.courseName }} · {{ quiz.questionCount }} întrebări · <span class="ph-mono">{{ formatDate(quiz.createdAt) }}</span>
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
  </v-container>
</template>

<script>
import { deleteQuiz, errorMessage, getCourses, getQuizzes } from '../api.js'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import PhIcon from '../components/PhIcon.vue'
import StatusChip from '../components/StatusChip.vue'
import { formatDate } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

// Toate quiz-urile, din toate cursurile: acelasi tipar ca CoursesPage, cu un filtru in plus.
export default {
  name: 'QuizzesPage',
  components: { ConfirmDialog, PhIcon, StatusChip },
  data () {
    return {
      quizzes: [],
      courses: [],
      courseId: null,
      search: '',
      loading: false,
      error: '',
      confirmOpen: false,
      toDelete: null,
      searchTimer: null
    }
  },
  computed: {
    courseItems () {
      return [{ title: 'Toate cursurile', value: null }, ...this.courses.map(c => ({ title: c.name, value: c.id }))]
    },
    confirmText () {
      return this.toDelete ? `Ștergi quiz-ul „${this.toDelete.title}” cu toate încercările lui?` : ''
    }
  },
  async mounted () {
    setCrumbs([{ label: 'Quiz-uri' }])
    try {
      this.courses = await getCourses()
    } catch (err) {
      this.error = errorMessage(err)
    }
    this.load()
  },
  unmounted () {
    clearTimeout(this.searchTimer)
  },
  methods: {
    formatDate,
    async load () {
      this.loading = true
      this.error = ''
      try {
        this.quizzes = await getQuizzes({ courseId: this.courseId, search: this.search })
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    },
    onSearch () {
      clearTimeout(this.searchTimer)
      this.searchTimer = setTimeout(() => this.load(), 300)
    },
    askDelete (quiz) {
      this.toDelete = quiz
      this.confirmOpen = true
    },
    async remove () {
      try {
        await deleteQuiz(this.toDelete.id)
        await this.load()
        // Numarul de quiz-uri din bara laterala se reincarca.
        ws.publish({ type: 'QUIZZES_CHANGED' })
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.filter-course { flex: 0 1 260px; min-width: 200px; }
.filter-search { flex: 1 1 260px; min-width: 200px; }
.meta { font-size: 12.5px; margin-top: 2px; }
.doc-link { color: var(--ph-text); text-decoration: none; font-weight: 500; }
.doc-link:hover { text-decoration: underline; }
.min-w-0 { min-width: 0; }
</style>
