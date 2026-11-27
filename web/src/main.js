import { createApp } from 'vue'
import { createVuetify } from 'vuetify'
import { ro } from 'vuetify/locale'
import 'vuetify/styles'
// Iconitele mdi raman doar pentru ce deseneaza Vuetify singur (sageata din v-select, v-radio, v-file-input);
// iconitele noastre sunt Lucide, prin PhIcon.
import '@mdi/font/css/materialdesignicons.css'
// Fonturile Geist sunt locale, din npm: designul arata la fel si fara internet, pe hotspot.
import '@fontsource/geist-sans/400.css'
import '@fontsource/geist-sans/500.css'
import '@fontsource/geist-sans/600.css'
import '@fontsource/geist-sans/700.css'
import '@fontsource/geist-mono/400.css'
import './styles/portelan.css'
import App from './App.vue'
import { router } from './router.js'
import { getToken } from './session.js'
import * as ws from './ws.js'

// Componentele Vuetify se importa automat, prin vite-plugin-vuetify; textele lui proprii sunt in romana (D53).
// Tema Portelan e definita o singura data, aici (spec design §6): componentele cer culori dupa rol
// (primary, surface, error), deci o culoare schimbata aici se schimba in toata aplicatia.
// defaults da fiecarei componente forma Portelan: fara umbre Material, colturi mici, campuri conturate.
const vuetify = createVuetify({
  locale: { locale: 'ro', messages: { ro } },
  theme: {
    defaultTheme: 'portelan',
    themes: {
      portelan: {
        dark: false,
        colors: {
          background: '#F7F7F8',
          surface: '#FFFFFF',
          'surface-light': '#F4F4F5',
          primary: '#09090B',
          'on-primary': '#FFFFFF',
          secondary: '#5F5F67',
          error: '#DC2626',
          success: '#16A34A',
          info: '#09090B'
        }
      }
    }
  },
  defaults: {
    VCard: { elevation: 0, rounded: 'lg', border: true },
    VBtn: { elevation: 0, rounded: 'md', class: 'text-none', letterSpacing: 0 },
    VTextField: { variant: 'outlined', density: 'comfortable', rounded: 'md' },
    VTextarea: { variant: 'outlined', density: 'comfortable', rounded: 'md' },
    VSelect: { variant: 'outlined', density: 'comfortable', rounded: 'md' },
    VFileInput: { variant: 'outlined', density: 'comfortable', rounded: 'md' },
    VChip: { rounded: 'pill', variant: 'outlined', size: 'small' },
    VAlert: { variant: 'tonal', rounded: 'md' }
  }
})

createApp(App).use(vuetify).use(router).mount('#app')

// Dupa un refresh, sesiunea e inca in localStorage: conexiunea live se redeschide.
if (getToken()) {
  ws.connect()
}
