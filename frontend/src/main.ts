import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import PrimeVue from 'primevue/config'
import Aura from '@primeuix/themes/aura'
import { definePreset } from '@primeuix/themes'
import ToastService from 'primevue/toastservice'
import './style.css'

const PingWatchTheme = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#f0fdfa',
      100: '#ccfbf1',
      200: '#99f6e4',
      300: '#5eead4',
      400: '#2dd4bf',
      500: '#286b70',
      600: '#235c61',
      700: '#1e4f53',
      800: '#193f42',
      900: '#143234',
      950: '#0d2324'
    }
  }
})

createApp(App)
  .use(createPinia())
  .use(router)
  .use(PrimeVue, { theme: { preset: PingWatchTheme, options: { darkModeSelector: '.app-dark' } } })
  .use(ToastService)
  .mount('#app')
