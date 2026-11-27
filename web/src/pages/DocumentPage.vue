<template>
  <v-container max-width="1240" class="py-8">
    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
    <div v-if="notFound" class="ph-empty">
      <PhIcon name="circle-alert" :size="28" />
      <p>Documentul nu există.</p>
      <v-btn to="/courses" variant="outlined">Înapoi la cursuri</v-btn>
    </div>

    <div v-else-if="doc" class="layout">
      <div class="content">
        <div class="d-flex ga-4 align-start mb-5">
          <span class="ph-tile head-tile"><PhIcon name="file-text" :size="20" /></span>
          <div class="min-w-0 flex-1-1">
            <h1 class="ph-title head-title">{{ doc.title }}</h1>
            <div class="meta ph-muted">
              <span><PhIcon name="file" :size="13" />{{ doc.originalFilename }}</span>
              <span v-if="doc.pageCount"><PhIcon name="layers" :size="13" />{{ pagesLabel(doc.pageCount) }}</span>
              <span v-if="doc.uploadedAt"><PhIcon name="clock" :size="13" /><span class="ph-mono">{{ formatDate(doc.uploadedAt) }}</span></span>
            </div>
          </div>
          <StatusChip :status="doc.status" />
        </div>
        <p v-if="doc.status === 'FAILED'" class="text-error mb-3">{{ doc.errorMessage }}</p>
        <AiLimitNote :text-length="doc.textLength" :ai-chars="doc.aiChars" />

        <div class="ph-seg mt-2 mb-4" role="tablist" aria-label="Secțiunile documentului">
          <v-btn v-for="t in tabs" :key="t.value" variant="text" size="small" role="tab" :aria-selected="tab === t.value"
                 :class="{ 'ph-on': tab === t.value }" @click="tab = t.value">
            <PhIcon :name="t.icon" class="mr-2" />{{ t.label }}
            <span v-if="t.value === 'quizzes' && quizCount !== null" class="count ph-mono">{{ quizCount }}</span>
          </v-btn>
        </div>
        <!-- Continutul se schimba prin estompare, nu prin alunecare laterala (spec design §6.5). -->
        <v-window v-model="tab">
          <v-window-item v-for="t in tabs" :key="t.value" :value="t.value" transition="fade-transition" reverse-transition="fade-transition">
            <SummaryTab v-if="t.value === 'summary'" :document-id="documentId" :ready="ready" />
            <ChatTab v-else-if="t.value === 'chat'" :document-id="documentId" :ready="ready" />
            <QuizzesTab v-else :document-id="documentId" :ready="ready" />
          </v-window-item>
        </v-window>
      </div>

      <DocumentActions class="rail" :course-id="doc.courseId" :ready="ready" @quiz="tab = 'quizzes'" @chat="tab = 'chat'" />
    </div>
  </v-container>
</template>

<script>
import { errorMessage, getDocument, getQuizzes } from '../api.js'
import AiLimitNote from '../components/AiLimitNote.vue'
import ChatTab from '../components/ChatTab.vue'
import DocumentActions from '../components/DocumentActions.vue'
import PhIcon from '../components/PhIcon.vue'
import QuizzesTab from '../components/QuizzesTab.vue'
import StatusChip from '../components/StatusChip.vue'
import SummaryTab from '../components/SummaryTab.vue'
import { formatDate, pagesLabel } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

const TABS = [
  { value: 'summary', label: 'Rezumat', icon: 'sparkles' },
  { value: 'chat', label: 'Chat', icon: 'message-circle' },
  { value: 'quizzes', label: 'Quiz-uri', icon: 'list-checks' }
]

// Pagina documentului: antetul si cele trei tab-uri. Daca documentul inca se proceseaza,
// pagina asculta DOCUMENT_READY si deblocheaza tab-urile fara refresh.
export default {
  name: 'DocumentPage',
  components: { AiLimitNote, ChatTab, DocumentActions, PhIcon, QuizzesTab, StatusChip, SummaryTab },
  data () {
    return { doc: null, notFound: false, error: '', tab: 'summary', quizCount: null, unsubscribe: null, tabs: TABS }
  },
  computed: {
    documentId () {
      return Number(this.$route.params.id)
    },
    ready () {
      return this.doc?.status === 'READY'
    }
  },
  watch: {
    documentId () {
      this.load()
    }
  },
  mounted () {
    this.load()
    this.unsubscribe = ws.subscribe(event => {
      const mine = (event.type === 'DOCUMENT_READY' || event.type === 'DOCUMENT_FAILED') &&
        event.data?.documentId === this.documentId
      if (mine || (event.type === 'SOCKET_OPEN' && this.doc && !this.ready)) {
        this.load()
      }
      // Numarul de pe tabul Quiz-uri urmeaza lista din QuizzesTab.
      if (event.type === 'QUIZ_READY' || event.type === 'QUIZ_FAILED' || event.type === 'QUIZZES_CHANGED') {
        this.loadQuizCount()
      }
    })
  },
  unmounted () {
    this.unsubscribe()
  },
  methods: {
    formatDate,
    pagesLabel,
    async loadQuizCount () {
      try {
        this.quizCount = (await getQuizzes({ documentId: this.documentId })).length
      } catch {
        this.quizCount = null
      }
    },
    async load () {
      this.error = ''
      try {
        this.doc = await getDocument(this.documentId)
        this.notFound = false
        setCrumbs([
          { label: 'Cursuri', to: '/courses' },
          { label: this.doc.courseName, to: `/courses/${this.doc.courseId}` },
          { label: this.doc.title }
        ])
        this.loadQuizCount()
      } catch (err) {
        if (err.response?.status === 404) {
          this.notFound = true
        } else {
          this.error = errorMessage(err)
        }
      }
    }
  }
}
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 236px;
  gap: 24px;
  align-items: start;
}

.head-tile { width: 44px; height: 44px; border-radius: 11px; }
.head-title { overflow-wrap: anywhere; }
.min-w-0 { min-width: 0; }

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 14px;
  margin-top: 4px;
  font-size: 12.5px;
}

.meta > span { display: inline-flex; align-items: center; gap: 5px; }

.count {
  margin-left: 6px;
  padding: 0 5px;
  border-radius: 4px;
  background: var(--ph-border);
  font-size: 10.5px;
}

/* Sub 1024px, coloana de actiuni trece sub continut (spec design §7.2). */
@media (max-width: 1023px) {
  .layout { grid-template-columns: minmax(0, 1fr); }
}
</style>
