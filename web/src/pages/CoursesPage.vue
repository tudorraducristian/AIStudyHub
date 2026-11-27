<template>
  <v-container max-width="900" class="py-8">
    <Teleport to="#topbar-actions" defer>
      <v-btn color="primary" @click="openCreate"><PhIcon name="plus" class="mr-2" />Curs nou</v-btn>
    </Teleport>

    <h1 class="ph-title mb-1">Cursurile mele</h1>
    <p class="ph-muted mb-6">Fiecare curs ține PDF-urile lui, cu rezumate, chat și quiz-uri.</p>

    <v-text-field v-model="search" label="Caută după nume" clearable @update:model-value="onSearch">
      <template #prepend-inner><PhIcon name="search" class="ph-muted" /></template>
    </v-text-field>

    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
    <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

    <div v-if="!loading && !error && courses.length === 0" class="ph-empty">
      <PhIcon name="inbox" :size="28" />
      <p>Niciun curs încă. Apasă «Curs nou».</p>
      <v-btn color="primary" @click="openCreate"><PhIcon name="plus" class="mr-2" />Curs nou</v-btn>
    </div>

    <v-card v-for="course in courses" :key="course.id" class="course mb-3" @click="$router.push(`/courses/${course.id}`)">
      <div class="d-flex ga-4 pa-4">
        <span class="ph-tile"><PhIcon name="book-open" :size="18" /></span>
        <div class="flex-1-1 min-w-0">
          <div class="course-name ph-ellipsis" :title="course.name">{{ course.name }}</div>
          <div v-if="course.description" class="ph-muted ph-clamp-2 mt-1">{{ course.description }}</div>
          <div class="ph-mono ph-muted course-date mt-2">{{ formatDate(course.createdAt) }}</div>
        </div>
        <v-menu location="bottom end">
          <template #activator="{ props }">
            <v-btn v-bind="props" icon variant="text" size="small" aria-label="Acțiuni curs" @click.stop>
              <PhIcon name="ellipsis" />
            </v-btn>
          </template>
          <v-list density="compact" min-width="160">
            <v-list-item @click="openEdit(course)">
              <template #prepend><PhIcon name="pencil" class="mr-3" /></template>
              <v-list-item-title>Editează</v-list-item-title>
            </v-list-item>
            <v-list-item base-color="error" @click="askDelete(course)">
              <template #prepend><PhIcon name="trash-2" class="mr-3" /></template>
              <v-list-item-title>Șterge</v-list-item-title>
            </v-list-item>
          </v-list>
        </v-menu>
      </div>
    </v-card>

    <v-dialog v-model="formOpen" max-width="560">
      <v-card class="pa-2">
        <v-card-title class="dialog-title">{{ editing ? 'Editează cursul' : 'Curs nou' }}</v-card-title>
        <v-card-text>
          <v-text-field v-model="form.name" label="Nume" counter="100" maxlength="100" />
          <v-textarea v-model="form.description" label="Descriere" counter="500" maxlength="500" rows="3" />
          <v-alert v-if="formError" type="error">{{ formError }}</v-alert>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="formOpen = false">Renunță</v-btn>
          <v-btn color="primary" variant="flat" :loading="saving" :disabled="saving" @click="save">Salvează</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <ConfirmDialog v-model="confirmOpen" title="Ștergi cursul?" :text="confirmText" @confirm="remove" />
  </v-container>
</template>

<script>
import { createCourse, deleteCourse, errorMessage, getCourses, updateCourse } from '../api.js'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import PhIcon from '../components/PhIcon.vue'
import { formatDate } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

// Tiparul paginilor cu lista si formular: mounted cere lista, data() o tine, template-ul o arata.
export default {
  name: 'CoursesPage',
  components: { ConfirmDialog, PhIcon },
  data () {
    return {
      courses: [],
      // Cautarea din bara laterala vine ca ?search=... (spec design §13).
      search: this.$route.query.search || '',
      loading: false,
      error: '',
      formOpen: false,
      editing: null,
      form: { name: '', description: '' },
      formError: '',
      saving: false,
      confirmOpen: false,
      toDelete: null,
      searchTimer: null
    }
  },
  computed: {
    confirmText () {
      return this.toDelete
        ? `Ștergi cursul „${this.toDelete.name}” cu toate documentele, rezumatele, conversațiile și quiz-urile lui?`
        : ''
    }
  },
  watch: {
    '$route.query.search' (value) {
      this.search = value || ''
      this.load()
    }
  },
  mounted () {
    setCrumbs([{ label: 'Cursuri' }])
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
        this.courses = await getCourses(this.search)
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    },
    // Cererea pleaca la 300 ms dupa ultima tasta, nu la fiecare litera.
    onSearch () {
      clearTimeout(this.searchTimer)
      this.searchTimer = setTimeout(() => this.load(), 300)
    },
    openCreate () {
      this.editing = null
      this.form = { name: '', description: '' }
      this.formError = ''
      this.formOpen = true
    },
    openEdit (course) {
      this.editing = course
      this.form = { name: course.name, description: course.description || '' }
      this.formError = ''
      this.formOpen = true
    },
    async save () {
      this.saving = true
      this.formError = ''
      try {
        if (this.editing) {
          await updateCourse(this.editing.id, this.form)
        } else {
          await createCourse(this.form)
        }
        this.formOpen = false
        await this.load()
        ws.publish({ type: 'COURSES_CHANGED' })
      } catch (err) {
        this.formError = errorMessage(err)
      } finally {
        this.saving = false
      }
    },
    askDelete (course) {
      this.toDelete = course
      this.confirmOpen = true
    },
    async remove () {
      try {
        await deleteCourse(this.toDelete.id)
        await this.load()
        ws.publish({ type: 'COURSES_CHANGED' })
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.course { cursor: pointer; }
.course:hover { border-color: #D4D4D8 !important; }
.course-name { font-size: 15px; font-weight: 600; letter-spacing: -0.01em; }
.course-date { font-size: 11.5px; }
.course .ph-clamp-2 { font-size: 13.5px; line-height: 1.5; }
.min-w-0 { min-width: 0; }
.dialog-title { font-size: 17px; font-weight: 600; letter-spacing: -0.01em; }
</style>
