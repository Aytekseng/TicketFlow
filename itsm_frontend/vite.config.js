import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(),tailwindcss()],
  // Read VITE_* variables from the shared .env in the repository root
  envDir: '..',
  server: {
    port: 8083,
    strictPort: true,
  }
})
