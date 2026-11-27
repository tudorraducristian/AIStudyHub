<template>
  <v-alert v-if="aiChars < textLength" type="info" variant="tonal" density="compact" class="my-2">
    AI-ul a văzut primele {{ format(aiChars) }} din {{ format(textLength) }} caractere.
  </v-alert>
</template>

<script>
// Nota despre limita de text (D7): apare doar cand AI-ul nu vede tot documentul.
export default {
  name: 'AiLimitNote',
  props: {
    textLength: { type: Number, required: true },
    aiChars: { type: Number, required: true }
  },
  methods: {
    format (n) {
      return n.toLocaleString('ro-RO')
    }
  }
}
</script>
