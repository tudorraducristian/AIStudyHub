<template>
  <v-app>
    <template v-if="!onLogin">
      <v-navigation-drawer v-model="drawer" :permanent="wide" :temporary="!wide" width="228" class="drawer">
        <AppSidebar />
      </v-navigation-drawer>
      <v-main class="main">
        <AppTopBar :show-menu="!wide" @menu="drawer = !drawer" />
        <router-view />
      </v-main>
    </template>
    <v-main v-else class="main">
      <router-view />
    </v-main>
  </v-app>
</template>

<script>
import { useDisplay } from 'vuetify'
import AppSidebar from './components/AppSidebar.vue'
import AppTopBar from './components/AppTopBar.vue'

// Scheletul Portelan (spec design §7.1): bara laterala si bara de sus. Sub 1024px, bara laterala devine sertar.
export default {
  name: 'App',
  components: { AppSidebar, AppTopBar },
  setup () {
    const { width } = useDisplay()
    return { width }
  },
  data () {
    return { drawer: true }
  },
  computed: {
    // Scheletul apare doar dupa ce router-ul a ales o pagina, si doar pe una care cere login. Altfel, in prima
    // clipa (ruta inca nerezolvata), clopotelul ar cere notificarile fara token si ar primi 401.
    onLogin () {
      return this.$route.matched.length === 0 || Boolean(this.$route.meta.public)
    },
    wide () {
      return this.width >= 1024
    }
  },
  watch: {
    wide: {
      immediate: true,
      handler (wide) {
        this.drawer = wide
      }
    },
    '$route.path' () {
      // Pe ecran ingust, sertarul se inchide dupa ce ai ales o pagina.
      if (!this.wide) {
        this.drawer = false
      }
    }
  }
}
</script>

<style scoped>
.drawer { border-right: 1px solid var(--ph-border) !important; }
.main { background: var(--ph-bg); min-height: 100dvh; }
</style>
