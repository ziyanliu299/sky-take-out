import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// The admin dashboard is served from /admin/ on the same origin as the API.
export default defineConfig({
  base: '/admin/',
  plugins: [vue()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } }
})
