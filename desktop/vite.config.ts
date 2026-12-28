import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { '@': path.resolve(import.meta.dirname, './src') } },
  clearScreen: false,
  // The files are read from disk, so one large file costs nothing.
  build: { chunkSizeWarningLimit: 1500 },
  server: { port: 5190, strictPort: true, host: '127.0.0.1', watch: { ignored: ['**/src-tauri/**'] } },
})
