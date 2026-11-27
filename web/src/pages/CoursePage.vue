<template>
  <v-container max-width="1000" class="py-8">
    <div v-if="notFound" class="ph-empty">
      <PhIcon name="circle-alert" :size="28" />
      <p>Cursul nu există.</p>
      <v-btn to="/courses" variant="outlined">Înapoi la cursuri</v-btn>
    </div>

    <template v-else>
      <Teleport to="#topbar-actions" defer>
        <v-btn color="primary" :disabled="!course" @click="openUpload"><PhIcon name="upload" class="mr-2" />Încarcă PDF</v-btn>
      </Teleport>

      <div class="d-flex ga-4 align-start mb-6">
        <span class="ph-tile head-tile"><PhIcon name="book-open" :size="20" /></span>
        <div class="min-w-0">
          <h1 class="ph-title head-title" :title="course ? course.name : ''">{{ course ? course.name : '' }}</h1>
          <p v-if="course && course.description" class="ph-muted mt-1">{{ course.description }}</p>
        </div>
      </div>

      <div class="d-flex flex-wrap ga-3 align-center mb-4">
        <div class="ph-seg" role="group" aria-label="Filtrează după stare">
          <v-btn v-for="item in statusItems" :key="item.title" variant="text" size="small"
                 :class="{ 'ph-on': status === item.value }" :aria-pressed="status === item.value"
                 @click="status = item.value; load()">{{ item.title }}</v-btn>
        </div>
        <v-text-field v-model="search" label="Caută după titlu" clearable hide-details class="search"
                      @update:model-value="onSearch">
          <template #prepend-inner><PhIcon name="search" class="ph-muted" /></template>
        </v-text-field>
      </div>

      <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
      <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

      <div v-if="!loading && !error && documents.length === 0" class="ph-empty">
        <PhIcon name="file-text" :size="28" />
        <p>Niciun document. Urcă un PDF cu «Încarcă PDF».</p>
      </div>

      <v-card v-if="documents.length">
        <div v-for="doc in documents" :key="doc.id" class="ph-row doc" role="link" tabindex="0"
             @click="$router.push(`/documents/${doc.id}`)" @keydown.enter="$router.push(`/documents/${doc.id}`)">
          <span class="ph-tile"><PhIcon name="file-text" :size="18" /></span>
          <div class="flex-1-1 min-w-0">
            <div class="ph-row-title" :title="doc.title">{{ doc.title }}</div>
            <div class="ph-muted meta">
              <span class="ph-mono">{{ formatDate(doc.uploadedAt) }}</span>
              <span v-if="doc.pageCount"> · {{ pagesLabel(doc.pageCount) }}</span>
            </div>
            <div v-if="doc.status === 'FAILED' && doc.errorMessage" class="text-error meta">{{ doc.errorMessage }}</div>
          </div>
          <StatusChip :status="doc.status" />
          <v-menu location="bottom end">
            <template #activator="{ props }">
              <v-btn v-bind="props" icon variant="text" size="small" aria-label="Acțiuni document" @click.stop @keydown.enter.stop>
                <PhIcon name="ellipsis" />
              </v-btn>
            </template>
            <v-list density="compact" min-width="160">
              <v-list-item base-color="error" @click="askDelete(doc)">
                <template #prepend><PhIcon name="trash-2" class="mr-3" /></template>
                <v-list-item-title>Șterge</v-list-item-title>
              </v-list-item>
            </v-list>
          </v-menu>
        </div>
      </v-card>

      <v-dialog v-model="uploadOpen" max-width="520">
        <v-card class="pa-2">
          <v-card-title class="dialog-title">Încarcă un PDF</v-card-title>
          <v-card-text>
            <p class="ph-muted mb-4">Textul se extrage în fundal; documentul apare imediat, cu starea „Se procesează”.</p>
            <v-file-input v-model="file" accept="application/pdf,.pdf" label="Alege un PDF" prepend-icon="" />
            <v-text-field v-model="title" label="Titlu (opțional)" counter="200" maxlength="200" />
            <v-alert v-if="uploadError" type="error">{{ uploadError }}</v-alert>
          </v-card-text>
          <v-card-actions>
            <v-spacer />
            <v-btn variant="text" @click="uploadOpen = false">Renunță</v-btn>
            <v-btn color="primary" variant="flat" :loading="uploading" :disabled="uploading || !file" @click="upload">Urcă</v-btn>
          </v-card-actions>
        </v-card>
      </v-dialog>

      <ConfirmDialog v-model="confirmOpen" title="Ștergi documentul?" :text="confirmText" @confirm="remove" />
    </template>
  </v-container>
</template>

<script>
import { deleteDocument, errorMessage, getCourses, getDocuments, uploadDocument } from '../api.js'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import PhIcon from '../components/PhIcon.vue'
import StatusChip from '../components/StatusChip.vue'
import { formatDate, pagesLabel } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

const MAX_BYTES = 20 * 1024 * 1024

// Pagina cursului: documentele lui, cu upload-ul si starea care se schimba live.
export default {
  name: 'CoursePage',
  components: { ConfirmDialog, PhIcon, StatusChip },
  data () {
    return {
      course: null,
      notFound: false,
      documents: [],
      status: null,
      search: '',
      statusItems: [
        { title: 'Toate', value: null },
        { title: 'Se procesează', value: 'PROCESSING' },
        { title: 'Gata', value: 'READY' },
        { title: 'Eșuat', value: 'FAILED' }
      ],
      loading: false,
      error: '',
      uploadOpen: false,
      file: null,
      title: '',
      uploading: false,
      uploadError: '',
      confirmOpen: false,
      toDelete: null,
      searchTimer: null,
      unsubscribe: null
    }
  },
  computed: {
    courseId () {
      return Number(this.$route.params.id)
    },
    confirmText () {
      return this.toDelete
        ? `Ștergi documentul „${this.toDelete.title}” cu rezumatele, conversațiile și quiz-urile lui?`
        : ''
    }
  },
  watch: {
    // Aceeasi pagina, alt curs: Vue refoloseste componenta, deci datele se cer din nou.
    courseId () {
      this.init()
    }
  },
  mounted () {
    this.init()
    // Doar evenimentele documentelor din cursul acesta reincarca lista; restul se ignora.
    // SOCKET_OPEN: linia s-a (re)deschis, poate s-au pierdut evenimente, deci lista se cere din nou.
    this.unsubscribe = ws.subscribe(event => {
      const mine = (event.type === 'DOCUMENT_READY' || event.type === 'DOCUMENT_FAILED') &&
        event.data?.courseId === this.courseId
      if ((mine || event.type === 'SOCKET_OPEN') && this.course) {
        this.load()
      }
    })
  },
  unmounted () {
    this.unsubscribe()
    clearTimeout(this.searchTimer)
  },
  methods: {
    formatDate,
    pagesLabel,
    async init () {
      this.notFound = false
      this.course = null
      setCrumbs([{ label: 'Cursuri', to: '/courses' }])
      try {
        this.course = (await getCourses()).find(c => c.id === this.courseId) || null
        this.notFound = !this.course
        if (this.course) {
          setCrumbs([{ label: 'Cursuri', to: '/courses' }, { label: this.course.name }])
        }
      } catch (err) {
        this.error = errorMessage(err)
        return
      }
      if (!this.notFound) {
        await this.load()
      }
    },
    async load () {
      this.loading = true
      this.error = ''
      try {
        this.documents = await getDocuments({ courseId: this.courseId, status: this.status, search: this.search })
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
    // Doua verificari pe client, fara nicio cerere: extensia si marimea. Serverul le verifica oricum din nou.
    async upload () {
      this.uploadError = ''
      const file = Array.isArray(this.file) ? this.file[0] : this.file
      if (!file || !file.name.toLowerCase().endsWith('.pdf')) {
        this.uploadError = 'Alege un fișier PDF.'
        return
      }
      if (file.size > MAX_BYTES) {
        this.uploadError = 'Fișierul depășește 20 MB.'
        return
      }
      this.uploading = true
      try {
        const doc = await uploadDocument(this.courseId, file, this.title)
        // 202: documentul apare imediat, „Se procesează”; WebSocket-ul anunta cand e gata.
        if (!this.documents.some(d => d.id === doc.id)) {
          this.documents.unshift(doc)
        }
        this.file = null
        this.title = ''
        this.uploadOpen = false
      } catch (err) {
        this.uploadError = errorMessage(err)
      } finally {
        this.uploading = false
      }
    },
    openUpload () {
      this.uploadError = ''
      this.uploadOpen = true
    },
    askDelete (doc) {
      this.toDelete = doc
      this.confirmOpen = true
    },
    async remove () {
      try {
        await deleteDocument(this.toDelete.id)
        await this.load()
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.doc { cursor: pointer; }
.doc:hover { background: var(--ph-subtle); }
.meta { font-size: 12.5px; margin-top: 2px; }
.head-tile { width: 44px; height: 44px; border-radius: 11px; }
.head-title { overflow-wrap: anywhere; }
.search { flex: 1 1 240px; min-width: 200px; }
.min-w-0 { min-width: 0; }
.dialog-title { font-size: 17px; font-weight: 600; letter-spacing: -0.01em; }
</style>
