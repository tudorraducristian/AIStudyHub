<template>
  <v-container max-width="900" class="py-8">
    <div class="d-flex align-center flex-wrap ga-3 mb-6">
      <div>
        <h1 class="ph-title mb-1">Notificări</h1>
        <p class="ph-muted mb-0">Ce s-a terminat în fundal: documente, rezumate și quiz-uri.</p>
      </div>
      <v-spacer />
      <v-switch v-model="unreadOnly" label="Doar necitite" color="primary" hide-details inset density="compact" @update:model-value="load" />
    </div>

    <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
    <div v-if="!loading && !error && notifications.length === 0" class="ph-empty">
      <PhIcon name="bell" :size="28" />
      <p>Nicio notificare.</p>
    </div>

    <v-card v-if="notifications.length">
      <div v-for="n in notifications" :key="n.id" class="ph-row note" :class="{ unread: !n.read }" role="button" tabindex="0"
           :aria-label="n.read ? n.message : `Necitită: ${n.message}`" @click="markRead(n)" @keydown.enter="markRead(n)">
        <span class="ph-tile"><PhIcon name="bell" :size="16" /></span>
        <div class="flex-1-1 min-w-0">
          <div class="message">{{ n.message }}</div>
          <div class="ph-muted ph-mono when">{{ formatDate(n.createdAt) }}</div>
        </div>
        <span v-if="!n.read" class="dot" />
      </div>
    </v-card>
  </v-container>
</template>

<script>
import { errorMessage, getNotifications, markNotificationRead } from '../api.js'
import PhIcon from '../components/PhIcon.vue'
import { formatDate } from '../format.js'
import { setCrumbs } from '../layout.js'
import * as ws from '../ws.js'

// Clopotelul, pe larg. Citirea unei notificari trimite NOTIFICATIONS_CHANGED, ca sa scada si clopotelul (D52).
export default {
  name: 'NotificationsPage',
  components: { PhIcon },
  data () {
    return { notifications: [], unreadOnly: false, loading: false, error: '', unsubscribe: null }
  },
  mounted () {
    setCrumbs([{ label: 'Notificări' }])
    this.load()
    this.unsubscribe = ws.subscribe(event => {
      if (event.notificationId || event.type === 'SOCKET_OPEN') {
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
      this.error = ''
      try {
        this.notifications = await getNotifications(this.unreadOnly)
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    },
    async markRead (notification) {
      if (notification.read) {
        return
      }
      try {
        await markNotificationRead(notification.id)
        notification.read = true
        ws.publish({ type: 'NOTIFICATIONS_CHANGED' })
        if (this.unreadOnly) {
          await this.load()
        }
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.note { cursor: pointer; }
.note:hover { background: var(--ph-subtle); }
.message { font-size: 14px; color: var(--ph-muted); }
.unread .message { font-weight: 600; color: var(--ph-text); }
.when { font-size: 11.5px; margin-top: 2px; }
.dot { flex-shrink: 0; width: 8px; height: 8px; border-radius: 50%; background: var(--ph-text); }
.min-w-0 { min-width: 0; }
</style>
