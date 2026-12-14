import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// The SPA runs on http://localhost:5173 and talks to the api-gateway (:7000) via Axios.
// No dev proxy is used on purpose: every request must go through the gateway so the
// JWT filter / CORS / Sentinel behaviour can be demonstrated end-to-end.
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    strictPort: true
  },
  preview: {
    host: '0.0.0.0',
    port: 5173,
    strictPort: true
  }
})
