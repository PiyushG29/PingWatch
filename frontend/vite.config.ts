import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('/node_modules/@primeuix/')) return 'primevue-theme'
          if (/\/node_modules\/primevue\/(column|datatable)\//.test(id)) return 'primevue-table'
          if (id.includes('/node_modules/primevue/')) return 'primevue'
        }
      }
    }
  }
})
