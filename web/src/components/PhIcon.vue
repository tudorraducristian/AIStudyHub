<template>
  <component :is="icon" :size="size" :stroke-width="1.75" aria-hidden="true" class="ph-icon" />
</template>

<script>
import {
  ArrowUp, ArrowUpRight, Bell, BookOpen, ChartColumn, Check, ChevronRight, CircleAlert, CircleCheck, CircleX, Clock,
  Copy, Ellipsis, File, FileText, GraduationCap, Inbox, Layers, ListChecks, LoaderCircle, LogOut, Menu, MessageCircle,
  Pencil, Plus, Search, Sparkles, Trash2, Upload, X
} from 'lucide-vue-next'

// Singurul loc din care vin iconitele (spec design §6.4): un singur set, Lucide, cu linie de 1,75.
// Numele sunt cele de pe lucide.dev, in kebab-case. Lista e scrisa de mana, ca build-ul sa ia doar iconitele folosite.
const ICONS = {
  'arrow-up': ArrowUp,
  'arrow-up-right': ArrowUpRight,
  bell: Bell,
  'book-open': BookOpen,
  'chart-column': ChartColumn,
  check: Check,
  'chevron-right': ChevronRight,
  'circle-alert': CircleAlert,
  'circle-check': CircleCheck,
  'circle-x': CircleX,
  clock: Clock,
  copy: Copy,
  ellipsis: Ellipsis,
  file: File,
  'file-text': FileText,
  'graduation-cap': GraduationCap,
  inbox: Inbox,
  layers: Layers,
  'list-checks': ListChecks,
  'loader-circle': LoaderCircle,
  'log-out': LogOut,
  menu: Menu,
  'message-circle': MessageCircle,
  pencil: Pencil,
  plus: Plus,
  search: Search,
  sparkles: Sparkles,
  'trash-2': Trash2,
  upload: Upload,
  x: X
}

export default {
  name: 'PhIcon',
  props: {
    name: { type: String, required: true },
    size: { type: Number, default: 16 }
  },
  computed: {
    icon () {
      return ICONS[this.name] || CircleAlert
    }
  }
}
</script>

<style scoped>
.ph-icon { flex-shrink: 0; }
</style>
