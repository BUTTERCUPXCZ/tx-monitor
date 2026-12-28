import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// The project key comes from the .env file in the repository root. It is public by design.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '../..', 'TXM_KEY_REACT')
  return {
    plugins: [react()],
    define: { __TXM_KEY__: JSON.stringify(env.TXM_KEY_REACT ?? '') },
    server: { host: 'localhost', port: 5180, strictPort: true },
  }
})
