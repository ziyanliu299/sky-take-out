import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// The customer site is served from the application root.
export default defineConfig({
  base: '/',
  plugins: [vue()],
  server: { port: 5174, proxy: { '/api': 'http://localhost:8080' } }
})
