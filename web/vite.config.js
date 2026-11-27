import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vuetify from 'vite-plugin-vuetify'

// strictPort: daca 5173 e ocupat, Vite se opreste cu un mesaj, nu muta web-ul pe 5174,
// unde CORS-ul serverului l-ar bloca fara o explicatie clara (D49).
export default defineConfig({
  plugins: [vue(), vuetify({ autoImport: true })],
  server: { port: 5173, strictPort: true }
})
