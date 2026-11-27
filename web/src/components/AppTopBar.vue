<template>
  <header class="topbar">
    <v-btn v-if="showMenu" icon variant="text" size="small" aria-label="Meniu" @click="$emit('menu')">
      <PhIcon name="menu" :size="18" />
    </v-btn>
    <nav class="crumbs" aria-label="Unde ești">
      <template v-for="(c, i) in crumbs" :key="i">
        <PhIcon v-if="i > 0" name="chevron-right" :size="13" class="sep" />
        <router-link v-if="c.to && i < crumbs.length - 1" :to="c.to" class="crumb ph-ellipsis" :title="c.label">{{ c.label }}</router-link>
        <span v-else class="crumb crumb--current ph-ellipsis" :title="c.label">{{ c.label }}</span>
      </template>
    </nav>
    <div class="actions">
      <NotificationBell />
      <div id="topbar-actions" class="page-actions" />
    </div>
  </header>
</template>

<script>
import { crumbs } from '../layout.js'
import NotificationBell from './NotificationBell.vue'
import PhIcon from './PhIcon.vue'

// Bara de sus Portelan (spec design §7.1): firimiturile, clopotelul si butonul principal al paginii.
// Paginile isi trimit butonul in #topbar-actions cu <Teleport defer>, deci logica lor ramane in pagina.
export default {
  name: 'AppTopBar',
  components: { NotificationBell, PhIcon },
  props: {
    showMenu: { type: Boolean, default: false }
  },
  emits: ['menu'],
  computed: {
    crumbs () {
      return crumbs.value
    }
  }
}
</script>

<style scoped>
.topbar {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 52px;
  padding: 0 16px 0 24px;
  border-bottom: 1px solid var(--ph-border);
  background: rgba(255, 255, 255, .7);
  backdrop-filter: blur(8px);
}

.crumbs {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: var(--ph-muted);
}

.crumb { max-width: 260px; color: var(--ph-muted); text-decoration: none; }
.crumb:hover { color: var(--ph-text); }
.crumb--current { color: var(--ph-text); font-weight: 500; }
.sep { color: var(--ph-faint); }

.actions { display: flex; align-items: center; gap: 8px; }
.page-actions { display: flex; align-items: center; gap: 8px; }

@media (max-width: 600px) {
  .topbar { padding: 0 8px; }
  .crumb { max-width: 120px; }
}
</style>
