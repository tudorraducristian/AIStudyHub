<template>
  <v-dialog :model-value="modelValue" max-width="440" @update:model-value="$emit('update:modelValue', $event)">
    <v-card class="pa-2">
      <v-card-title class="title">{{ title }}</v-card-title>
      <v-card-text class="ph-muted">{{ text }}</v-card-text>
      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="$emit('update:modelValue', false)">Renunță</v-btn>
        <v-btn color="error" variant="flat" @click="confirm"><PhIcon name="trash-2" class="mr-2" />Șterge</v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script>
import PhIcon from './PhIcon.vue'

// Confirmarea unei stergeri. Pagina o deschide cu v-model si afla raspunsul din evenimentul „confirm”.
export default {
  name: 'ConfirmDialog',
  components: { PhIcon },
  props: {
    modelValue: { type: Boolean, default: false },
    title: { type: String, default: 'Confirmă ștergerea' },
    text: { type: String, default: '' }
  },
  emits: ['update:modelValue', 'confirm'],
  methods: {
    confirm () {
      this.$emit('update:modelValue', false)
      this.$emit('confirm')
    }
  }
}
</script>

<style scoped>
.title { font-size: 16px; font-weight: 600; letter-spacing: -0.01em; }
</style>
