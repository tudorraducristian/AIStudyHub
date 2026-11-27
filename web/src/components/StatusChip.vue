<template>
  <span class="status" :class="{ 'status--error': meta.tone === 'error' }">
    <PhIcon v-if="meta.icon" :name="ICON[meta.icon]" :size="13" :class="{ 'ph-spin': meta.icon === 'loader' }" />
    {{ meta.label }}
  </span>
</template>

<script>
import { statusMeta } from '../format.js'
import PhIcon from './PhIcon.vue'

// Starea documentului cu iconita si text, nu doar cu culoare (spec design §6.1). Rosul doar pentru "Esuat".
const ICON = { loader: 'loader-circle', check: 'circle-check', x: 'circle-x' }

export default {
  name: 'StatusChip',
  components: { PhIcon },
  props: {
    status: { type: String, required: true }
  },
  computed: {
    meta () {
      return statusMeta(this.status)
    }
  },
  created () {
    this.ICON = ICON
  }
}
</script>

<style scoped>
.status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  padding: 3px 10px 3px 8px;
  border: 1px solid var(--ph-border);
  border-radius: 99px;
  background: var(--ph-surface);
  box-shadow: var(--ph-shadow-sm);
  font-size: 12px;
  font-weight: 500;
  color: var(--ph-text);
  white-space: nowrap;
}

.status--error {
  border-color: rgba(220, 38, 38, .35);
  color: var(--ph-error);
}
</style>
