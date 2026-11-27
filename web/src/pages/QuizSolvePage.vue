<template>
  <v-container max-width="820" class="py-8">
    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
    <div v-if="notFound" class="ph-empty">
      <PhIcon name="circle-alert" :size="28" />
      <p>Quiz-ul nu există.</p>
      <v-btn to="/quizzes" variant="outlined">Înapoi la quiz-uri</v-btn>
    </div>

    <template v-else-if="quiz">
      <h1 class="ph-title mb-1">{{ quiz.title }}</h1>
      <p class="ph-muted mb-6">
        Din <router-link :to="`/documents/${quiz.documentId}`" class="doc-link">{{ quiz.documentTitle }}</router-link>
        · {{ quiz.questions.length }} întrebări
      </p>
      <div v-if="quiz.status !== 'READY'" class="ph-empty"><PhIcon name="loader-circle" :size="24" class="ph-spin" />Quiz-ul nu e încă gata.</div>

      <!-- Etapa 1: raspunsurile. -->
      <template v-else-if="!result">
        <v-card v-for="(q, i) in quiz.questions" :key="q.id" class="pa-5 mb-4">
          <div class="d-flex ga-3 mb-4">
            <span class="num ph-mono">{{ pad(i + 1) }}</span>
            <h2 class="question">{{ q.text }}</h2>
          </div>
          <div role="radiogroup" :aria-label="`Întrebarea ${i + 1}`" class="options">
            <button v-for="o in options(q)" :key="o.key" type="button" role="radio" class="option"
                    :class="{ 'option--on': answers[q.id] === o.key }" :aria-checked="answers[q.id] === o.key"
                    @click="choose(q.id, o.key)">
              <span class="key ph-mono">{{ o.key }}</span>
              <span class="flex-1-1">{{ o.text }}</span>
            </button>
          </div>
        </v-card>
        <div class="d-flex align-center ga-3">
          <v-btn color="primary" size="large" :loading="sending" :disabled="!canSubmit" @click="submit">
            Trimite răspunsurile
          </v-btn>
          <span class="ph-muted small">{{ answeredCount }} din {{ quiz.questions.length }} cu răspuns</span>
        </div>
      </template>

      <!-- Etapa 2: rezultatul, cu baremul (D17). -->
      <template v-else>
        <v-card class="pa-5 mb-5 score">
          <div class="ph-label mb-1">Scorul tău</div>
          <div class="big ph-mono">{{ result.score }}<span> din {{ result.totalQuestions }}</span></div>
          <v-progress-linear :model-value="percent" color="primary" bg-color="surface-light" bg-opacity="1" height="6" rounded class="my-2" />
          <div class="ph-muted small">{{ percent }}% corect</div>
        </v-card>
        <v-card v-for="(a, i) in result.answers" :key="a.questionId" class="pa-5 mb-4">
          <div class="d-flex ga-3 mb-4 align-start">
            <span class="num ph-mono">{{ pad(i + 1) }}</span>
            <h2 class="question flex-1-1">{{ a.text }}</h2>
            <span class="verdict" :class="a.chosenOption === a.correctOption ? 'verdict--ok' : 'verdict--bad'">
              <PhIcon :name="a.chosenOption === a.correctOption ? 'circle-check' : 'circle-x'" :size="14" />
              {{ a.chosenOption === a.correctOption ? 'Corect' : 'Greșit' }}
            </span>
          </div>
          <div class="options">
            <div v-for="o in options(question(a.questionId))" :key="o.key" class="option option--static" :class="optionClass(a, o.key)">
              <span class="key ph-mono">{{ o.key }}</span>
              <span class="flex-1-1">{{ o.text }}</span>
              <span v-if="o.key === a.correctOption" class="tag tag--ok"><PhIcon name="circle-check" :size="14" />corect</span>
              <span v-else-if="o.key === a.chosenOption" class="tag tag--bad"><PhIcon name="circle-x" :size="14" />ales</span>
            </div>
          </div>
          <p class="mt-3 mb-0 ph-muted small">{{ a.explanation }}</p>
        </v-card>
        <v-btn color="primary" class="mr-2" @click="restart">Rezolvă din nou</v-btn>
        <v-btn variant="outlined" :to="`/documents/${quiz.documentId}`">Înapoi la document</v-btn>
      </template>
    </template>
  </v-container>
</template>

<script>
import { errorMessage, getQuiz, submitAttempt } from '../api.js'
import PhIcon from '../components/PhIcon.vue'
import { localIso } from '../format.js'
import { setCrumbs } from '../layout.js'

// Formularul in doua etape: intai raspunsurile, fara barem; dupa trimitere, rezultatul cu baremul.
export default {
  name: 'QuizSolvePage',
  components: { PhIcon },
  data () {
    return {
      quiz: null,
      notFound: false,
      error: '',
      answers: {},
      answeredAt: {},
      startedAt: new Date(),
      sending: false,
      result: null
    }
  },
  computed: {
    canSubmit () {
      return !this.sending && this.quiz?.questions.every(q => this.answers[q.id])
    },
    percent () {
      return this.result ? Math.round(this.result.score * 100 / this.result.totalQuestions) : 0
    },
    answeredCount () {
      return Object.keys(this.answers).length
    }
  },
  mounted () {
    this.load()
  },
  methods: {
    async load () {
      try {
        this.quiz = await getQuiz(Number(this.$route.params.id))
        this.startedAt = new Date()
        setCrumbs([{ label: 'Quiz-uri', to: '/quizzes' }, { label: this.quiz.title }])
      } catch (err) {
        if (err.response?.status === 404) {
          this.notFound = true
        } else {
          this.error = errorMessage(err)
        }
      }
    },
    options (q) {
      return [
        { key: 'A', text: q.optionA }, { key: 'B', text: q.optionB },
        { key: 'C', text: q.optionC }, { key: 'D', text: q.optionD }
      ]
    },
    question (id) {
      return this.quiz.questions.find(q => q.id === id)
    },
    // Fiecare raspuns isi tine ora; pe telefon conteaza, aici o trimitem la fel.
    choose (questionId, option) {
      this.answers = { ...this.answers, [questionId]: option }
      this.answeredAt = { ...this.answeredAt, [questionId]: new Date() }
    },
    // Corpul cererii se construieste din data(); orele pleaca prin localIso, fara fus orar (D51).
    async submit () {
      if (!this.canSubmit) {
        return
      }
      this.sending = true
      this.error = ''
      try {
        this.result = await submitAttempt(this.quiz.id, {
          startedAt: localIso(this.startedAt),
          answers: this.quiz.questions.map(q => ({
            questionId: q.id,
            chosenOption: this.answers[q.id],
            answeredAt: localIso(this.answeredAt[q.id])
          }))
        })
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.sending = false
      }
    },
    // 1 -> "01": numerotarea intrebarilor, ca in macheta Portelan.
    pad (n) {
      return String(n).padStart(2, '0')
    },
    // Corectura: verde pentru varianta corecta, rosu pentru cea aleasa gresit, mereu cu iconita si text.
    optionClass (answer, key) {
      if (key === answer.correctOption) {
        return 'option--ok'
      }
      if (key === answer.chosenOption) {
        return 'option--bad'
      }
      return ''
    },
    restart () {
      this.result = null
      this.answers = {}
      this.answeredAt = {}
      this.startedAt = new Date()
      window.scrollTo(0, 0)
    }
  }
}
</script>

<style scoped>
.doc-link { color: var(--ph-text); font-weight: 500; text-decoration: none; }
.doc-link:hover { text-decoration: underline; }
.num { padding-top: 3px; font-size: 12px; color: var(--ph-faint); }
.question { font-size: 16px; font-weight: 600; line-height: 1.45; letter-spacing: -0.01em; }
.options { display: flex; flex-direction: column; gap: 8px; }

.option {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  min-height: 48px;
  padding: 10px 14px;
  border: 1px solid var(--ph-border);
  border-radius: 10px;
  background: var(--ph-surface);
  color: var(--ph-text);
  font: inherit;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
}

.option:hover { border-color: #D4D4D8; background: var(--ph-subtle); }

.option--on,
.option--on:hover {
  border-color: var(--ph-text);
  box-shadow: inset 0 0 0 0.5px var(--ph-text);
  background: var(--ph-subtle);
}

.option--static { cursor: default; }
.option--static:hover { border-color: var(--ph-border); background: var(--ph-surface); }
.option--ok, .option--ok:hover { border-color: rgba(22, 163, 74, .5); background: rgba(22, 163, 74, .06); }
.option--bad, .option--bad:hover { border-color: rgba(220, 38, 38, .5); background: rgba(220, 38, 38, .05); }

.key {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border: 1px solid var(--ph-border);
  border-radius: 7px;
  background: var(--ph-subtle);
  font-size: 12px;
}

.option--on .key { background: var(--ph-text); border-color: var(--ph-text); color: #FFFFFF; }

.tag, .verdict {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
}

.tag--ok, .verdict--ok { color: #15803D; }
.tag--bad, .verdict--bad { color: var(--ph-error); }

.big { font-size: 34px; font-weight: 600; letter-spacing: -0.04em; line-height: 1.1; }
.big span { font-size: 16px; color: var(--ph-muted); }
.small { font-size: 13px; }
</style>
