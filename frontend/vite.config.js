import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const backend = 'http://localhost:8083'
const proxy = { target: backend, xfwd: true }

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api/listing-distance': { target: backend, ws: true },
      '/api': proxy,
      '/oauth2': proxy,
      '/login/oauth2': proxy,
    },
  },
})
