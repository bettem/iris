import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [react()],
  server: {
    // `npm run dev`: the API calls are same-origin relative URLs, so send them to the Spring Boot server.
    // In production the server serves this UI itself, so no proxy is involved.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
