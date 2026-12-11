import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Forward API calls and backend-served images to Spring Boot during development.
    proxy: {
      '/api': 'http://localhost:8080',
      '/sample-covers': 'http://localhost:8080',
    },
  },
})
