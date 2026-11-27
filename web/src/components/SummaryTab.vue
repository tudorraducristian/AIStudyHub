<template>
  <div>
    <div v-if="!ready" class="ph-empty"><PhIcon name="loader-circle" :size="24" class="ph-spin" />Documentul nu e încă gata.</div>
    <template v-else>
      <v-btn color="primary" :loading="creating" :disabled="creating" class="mb-4" @click="generate">
        <PhIcon name="sparkles" class="mr-2" />Generează rezumat
      </v-btn>
      <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
      <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />
      <div v-if="!loading && summaries.length === 0" class="ph-empty">
        <PhIcon name="sparkles" :size="24" />Niciun rezumat încă.
      </div>

      <v-card v-for="summary in summaries" :key="summary.id" class="summary mb-3">
        <div class="head">
          <span class="ph-tile ph-tile--dark ai"><PhIcon name="sparkles" :size="14" /></span>
          <div class="min-w-0">
            <div class="head-title">Rezumat făcut de AI</div>
            <div class="ph-muted head-meta">
              <span v-if="summary.modelName">{{ summary.modelName }} · rulează local · </span>
              <span class="ph-mono">{{ formatDate(summary.createdAt) }}</span>
            </div>
          </div>
          <v-spacer />
          <StatusChip v-if="summary.status !== 'READY'" :status="summary.status" />
          <v-btn v-else icon variant="outlined" size="small" class="copy"
                 :aria-label="copiedId === summary.id ? 'Copiat' : 'Copiază rezumatul'"
                 :title="copiedId === summary.id ? 'Copiat' : 'Copiază rezumatul'" @click="copy(summary)">
            <PhIcon :name="copiedId === summary.id ? 'check' : 'copy'" :size="14" />
          </v-btn>
        </div>
        <div class="body">
          <div v-if="summary.status === 'READY'" class="summary-text">{{ summary.content }}</div>
          <p v-else-if="summary.status === 'PROCESSING'" class="ph-muted mb-0">AI-ul scrie rezumatul. Durează de obicei între jumătate de minut și două minute.</p>
          <template v-else-if="summary.status === 'FAILED'">
            <p class="text-error mb-2">Rezumatul a eșuat.</p>
            <v-btn size="small" variant="outlined" :disabled="creating" @click="generate">Încearcă din nou</v-btn>
          </template>
        </div>
      </v-card>
    </template>
  </div>
</template>

<script>
import { createSummary, errorMessage, getSummaries } from '../api.js'
import { formatDate } from '../format.js'
import * as ws from '../ws.js'
import PhIcon from './PhIcon.vue'
import StatusChip from './StatusChip.vue'

// Tab-ul de rezumat: aceeasi forma ca pagina cursului, o lista care se schimba live.
export default {
  name: 'SummaryTab',
  components: { PhIcon, StatusChip },
  props: {
    documentId: { type: Number, required: true },
    ready: { type: Boolean, default: false }
  },
  data () {
    return { summaries: [], loading: false, creating: false, error: '', copiedId: null, unsubscribe: null }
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
      const mine = (event.type === 'SUMMARY_READY' || event.type === 'SUMMARY_FAILED') &&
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
    // Copiaza textul rezumatului; iconita devine bifa doua secunde, ca semn ca a mers.
    async copy (summary) {
      try {
        await navigator.clipboard.writeText(summary.content)
        this.copiedId = summary.id
        setTimeout(() => {
          if (this.copiedId === summary.id) {
            this.copiedId = null
          }
        }, 2000)
      } catch {
        this.error = 'Browserul n-a permis copierea.'
      }
    },
    async load () {
      this.loading = true
      this.error = ''
      try {
        this.summaries = await getSummaries(this.documentId)
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    },
    // Butonul e dezactivat cat cererea e in zbor: un dublu-click trimite un singur POST.
    async generate () {
      if (this.creating) {
        return
      }
      this.creating = true
      this.error = ''
      try {
        const summary = await createSummary(this.documentId)
        if (!this.summaries.some(s => s.id === summary.id)) {
          this.summaries.unshift(summary)
        }
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.creating = false
      }
    }
  }
}
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  border-bottom: 1px solid var(--ph-border);
}

.ai { width: 28px; height: 28px; border-radius: 8px; }
.head-title { font-weight: 600; font-size: 13.5px; }
.head-meta { font-size: 12px; }
.copy { border-color: var(--ph-border) !important; }
.min-w-0 { min-width: 0; }
.body { padding: 16px 18px 18px; }

/* Text lung de citit: 14px, rand de 1,6 si cel mult ~72 de caractere pe rand (spec design §7.2). */
.summary-text {
  max-width: 72ch;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
}
</style>
