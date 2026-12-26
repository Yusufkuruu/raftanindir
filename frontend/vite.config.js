import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // Geliştirirken /api istekleri Spring Boot'a gider
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
