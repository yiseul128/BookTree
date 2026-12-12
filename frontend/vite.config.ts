import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  build: {
    rolldownOptions: {
      onwarn(warning, defaultHandler) {
        // React Flow's react-compiler-runtime dependency has a "use no memo" directive that the
        // bundler drops; this is expected and harmless, so don't report it.
        if (warning.code === 'MODULE_LEVEL_DIRECTIVE' && warning.id?.includes('react-compiler-runtime')) {
          return
        }
        defaultHandler(warning)
      },
    },
  },
  server: {
    port: 5173,
    // Forward API calls and backend-served images to Spring Boot during development.
    proxy: {
      '/api': 'http://localhost:8080',
      '/sample-covers': 'http://localhost:8080',
    },
  },
})
