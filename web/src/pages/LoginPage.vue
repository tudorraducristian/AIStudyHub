<template>
  <div class="login">
    <v-card class="login-card pa-8">
      <div class="text-center mb-6">
        <span class="ph-tile ph-tile--dark logo"><PhIcon name="graduation-cap" :size="24" /></span>
        <h1 class="ph-title mt-4">{{ tab === 'login' ? 'Intră în AI Study Hub' : 'Cont nou în AI Study Hub' }}</h1>
        <p class="ph-muted mt-1">Rezumate, chat și quiz-uri din cursurile tale, cu AI local.</p>
      </div>

      <div class="ph-seg w-100 mb-5" role="tablist">
        <v-btn class="flex-1-1" variant="text" role="tab" :aria-selected="tab === 'login'" :class="{ 'ph-on': tab === 'login' }"
               @click="tab = 'login'">Intră în cont</v-btn>
        <v-btn class="flex-1-1" variant="text" role="tab" :aria-selected="tab === 'register'" :class="{ 'ph-on': tab === 'register' }"
               @click="tab = 'register'">Cont nou</v-btn>
      </div>

      <v-form @submit.prevent="submit">
        <v-text-field v-model="email" label="Email" type="email" autocomplete="email" />
        <v-text-field v-model="password" label="Parolă" type="password"
                      :autocomplete="tab === 'login' ? 'current-password' : 'new-password'" />
        <v-text-field v-if="tab === 'register'" v-model="displayName" label="Numele afișat" counter="50" autocomplete="name" />
        <v-alert v-if="error" type="error" class="mb-4">{{ error }}</v-alert>
        <v-btn type="submit" color="primary" size="large" block :loading="loading" :disabled="loading">
          {{ tab === 'login' ? 'Intră' : 'Creează contul' }}
        </v-btn>
      </v-form>
    </v-card>
  </div>
</template>

<script>
import { errorMessage, login, register } from '../api.js'
import PhIcon from '../components/PhIcon.vue'
import { saveSession } from '../session.js'
import * as ws from '../ws.js'

export default {
  name: 'LoginPage',
  components: { PhIcon },
  data () {
    return {
      tab: 'login',
      email: '',
      password: '',
      displayName: '',
      error: '',
      loading: false
    }
  },
  watch: {
    tab () {
      this.error = ''
    }
  },
  methods: {
    async submit () {
      this.error = ''
      this.loading = true
      try {
        if (this.tab === 'register') {
          await register({ email: this.email, password: this.password, displayName: this.displayName })
        }
        // Dupa contul nou, login-ul se face automat (spec §5.3).
        const session = await login({ email: this.email, password: this.password })
        saveSession(session)
        ws.connect()
        this.$router.push('/courses')
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.login {
  display: grid;
  place-items: center;
  min-height: 100dvh;
  padding: 24px 16px;
}

.login-card { width: 100%; max-width: 400px; }
.logo { width: 48px; height: 48px; border-radius: 13px; }
</style>
