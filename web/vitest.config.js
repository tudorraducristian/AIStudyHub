import { defineConfig } from 'vitest/config'

// Testele acopera doar calculele fara ecran (format.js, layout.js), deci ruleaza in Node,
// fara pluginurile Vue si Vuetify din vite.config.js.
export default defineConfig({
  test: {
    environment: 'node',
    include: ['src/**/*.test.js']
  }
})
