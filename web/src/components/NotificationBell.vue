<template>
  <v-btn icon variant="text" size="small" :aria-label="label" :title="label" @click="$router.push('/notifications')">
    <v-badge v-if="count > 0" :content="count >= 50 ? '50+' : count" color="primary">
      <PhIcon name="bell" :size="18" />
    </v-badge>
    <PhIcon v-else name="bell" :size="18" />
  </v-btn>
</template>

<script>
import { getNotifications } from '../api.js'
import * as ws from '../ws.js'
import PhIcon from './PhIcon.vue'

// Clopotelul: cate notificari necitite exista. Creste live si se reincarca cand pagina de notificari le schimba.
export default {
  name: 'NotificationBell',
  components: { PhIcon },
  data () {
    return { count: 0, unsubscribe: null }
  },
  computed: {
    label () {
      return this.count > 0 ? `Notificări, ${this.count} necitite` : 'Notificări'
    }
  },
  mounted () {
    this.load()
    this.unsubscribe = ws.subscribe(event => {
      if (event.type === 'NOTIFICATIONS_CHANGED' || event.type === 'SOCKET_OPEN') {
        this.load()
      } else if (event.notificationId) {
        this.count += 1
      }
    })
  },
  unmounted () {
    this.unsubscribe()
  },
  methods: {
    async load () {
      try {
        this.count = (await getNotifications(true)).length
      } catch {
        // Clopotelul nu arata erori; pagina deschisa le arata pe ale ei.
      }
    }
  }
}
</script>
