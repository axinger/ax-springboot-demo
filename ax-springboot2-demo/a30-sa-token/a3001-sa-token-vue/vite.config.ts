import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    host: '0.0.0.0',
    proxy: {
      // 代理到后端 Spring Boot（端口 13001）
      '/api': {
        target: 'http://localhost:13001',
        changeOrigin: true,
        rewrite: (p:string) => p.replace(/^\/api/, '')
      }
    }
  }
})
