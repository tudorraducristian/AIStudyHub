<template>
  <nav class="sidebar" aria-label="Navigare principală">
    <router-link to="/courses" class="brand">
      <span class="ph-tile ph-tile--dark brand-tile"><PhIcon name="graduation-cap" :size="18" /></span>
      <span class="brand-name">AI Study Hub</span>
    </router-link>

    <label class="search">
      <PhIcon name="search" />
      <input ref="search" v-model="text" type="search" placeholder="Caută cursuri" aria-label="Caută cursuri"
             @keydown.enter="goSearch">
      <kbd class="ph-mono">Ctrl K</kbd>
    </label>

    <div class="ph-label group">Spațiu de lucru</div>
    <router-link v-for="item in items" :key="item.to" :to="item.to" class="nav" active-class="nav--on">
      <PhIcon :name="item.icon" />
      <span>{{ item.label }}</span>
      <span v-if="item.count !== null" class="count ph-mono">{{ item.count }}</span>
      <span v-if="item.dot" class="dot" aria-label="Notificări necitite" />
    </router-link>

    <template v-if="recent.length > 0">
      <div class="ph-label group">Recente</div>
      <router-link v-for="c in recent" :key="c.id" :to="`/courses/${c.id}`" class="nav nav--small" :title="c.name">
        <span class="square" />
        <span class="ph-ellipsis">{{ c.name }}</span>
      </router-link>
    </template>

    <div class="account">
      <span class="avatar">{{ initials }}</span>
      <span class="ph-ellipsis account-name" :title="displayName">{{ displayName }}</span>
      <v-btn icon variant="text" size="small" aria-label="Ieșire" title="Ieșire" @click="exit">
        <PhIcon name="log-out" />
      </v-btn>
    </div>
  </nav>
</template>

<script>
import { getCourses, getNotifications, getQuizzes, logout } from '../api.js'
import { isSearchShortcut, recentCourses, searchRoute } from '../layout.js'
import { clearSession, getDisplayName } from '../session.js'
import * as ws from '../ws.js'
import PhIcon from './PhIcon.vue'

// Bara laterala Portelan (spec design §7.1): logo, cautarea cu Ctrl K, cele patru pagini cu numere,
// ultimele cursuri si contul. Numerele se reincarca la schimbarea paginii si la evenimentele live.
export default {
  name: 'AppSidebar',
  components: { PhIcon },
  data () {
    return { text: '', courses: [], quizCount: null, unread: 0, unsubscribe: null }
  },
  computed: {
    items () {
      return [
        { to: '/courses', label: 'Cursuri', icon: 'book-open', count: this.courses.length, dot: false },
        { to: '/quizzes', label: 'Quiz-uri', icon: 'list-checks', count: this.quizCount, dot: false },
        { to: '/progress', label: 'Progres', icon: 'chart-column', count: null, dot: false },
        { to: '/notifications', label: 'Notificări', icon: 'bell', count: null, dot: this.unread > 0 }
      ]
    },
    recent () {
      return recentCourses(this.courses)
    },
    displayName () {
      // $route se schimba la fiecare navigare, deci numele se citeste din nou dupa login.
      return (this.$route.path && getDisplayName()) || ''
    },
    initials () {
      return this.displayName.split(/\s+/).filter(Boolean).slice(0, 2).map(w => w[0].toUpperCase()).join('')
    }
  },
  watch: {
    '$route.path' () {
      this.load()
    }
  },
  mounted () {
    this.load()
    window.addEventListener('keydown', this.onKey)
    this.unsubscribe = ws.subscribe(event => {
      // COURSES_CHANGED vine din pagina Cursuri, dupa ce ai creat, editat sau sters un curs.
      if (['SOCKET_OPEN', 'QUIZ_READY', 'NOTIFICATIONS_CHANGED', 'COURSES_CHANGED', 'QUIZZES_CHANGED'].includes(event.type)) {
        this.load()
      } else if (event.notificationId) {
        this.unread += 1
      }
    })
  },
  unmounted () {
    window.removeEventListener('keydown', this.onKey)
    this.unsubscribe()
  },
  methods: {
    async load () {
      try {
        const [courses, quizzes, unread] = await Promise.all([getCourses(), getQuizzes(), getNotifications(true)])
        this.courses = courses
        this.quizCount = quizzes.length
        this.unread = unread.length
      } catch {
        // Bara laterala nu arata erori; pagina deschisa le arata pe ale ei.
      }
    },
    onKey (e) {
      if (isSearchShortcut(e)) {
        e.preventDefault()
        this.$refs.search.focus()
      }
    },
    goSearch () {
      this.$router.push(searchRoute(this.text))
    },
    async exit () {
      try {
        await logout()
      } catch {
        // Iesirea merge si daca serverul nu raspunde sau token-ul a expirat deja.
      }
      clearSession()
      ws.disconnect()
      this.$router.replace('/login')
    }
  }
}
</script>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  gap: 2px;
  height: 100%;
  padding: 16px 12px;
  background: var(--ph-sidebar);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 2px 6px 14px;
  color: var(--ph-text);
  text-decoration: none;
}

.brand-tile { width: 32px; height: 32px; border-radius: 9px; }
.brand-name { font-size: 14px; font-weight: 600; letter-spacing: -0.02em; }

.search {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  padding: 0 8px 0 10px;
  height: 36px;
  border: 1px solid var(--ph-border);
  border-radius: 9px;
  background: var(--ph-surface);
  color: var(--ph-muted);
  box-shadow: var(--ph-shadow-sm);
  cursor: text;
}

.search:focus-within { border-color: var(--ph-text); }

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  color: var(--ph-text);
  font: inherit;
  font-size: 13px;
}

.search input::placeholder { color: var(--ph-muted); }
.search input::-webkit-search-cancel-button { display: none; }

kbd {
  padding: 1px 6px;
  border: 1px solid var(--ph-border);
  border-radius: 5px;
  background: var(--ph-subtle);
  font-size: 10.5px;
  color: var(--ph-muted);
}

.group { padding: 14px 10px 6px; }

.nav {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 36px;
  padding: 0 10px;
  border-radius: 8px;
  color: var(--ph-muted);
  font-size: 13.5px;
  font-weight: 500;
  text-decoration: none;
}

.nav:hover { background: var(--ph-subtle); color: var(--ph-text); }

.nav--on,
.nav--on:hover {
  background: var(--ph-surface);
  color: var(--ph-text);
  box-shadow: 0 0 0 1px var(--ph-border), var(--ph-shadow-sm);
}

.nav--small { font-size: 13px; }

.count { margin-left: auto; font-size: 11px; color: var(--ph-faint); }
.dot { margin-left: auto; width: 7px; height: 7px; border-radius: 50%; background: var(--ph-text); }

.square {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border: 1.5px solid var(--ph-faint);
  border-radius: 3px;
}

.account {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: auto;
  padding: 8px 6px 8px 10px;
  border: 1px solid var(--ph-border);
  border-radius: 10px;
  background: var(--ph-surface);
}

.avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--ph-gradient-dark);
  color: #FFFFFF;
  font-size: 11px;
  font-weight: 600;
}

.account-name { flex: 1; font-size: 13px; font-weight: 600; }
</style>
