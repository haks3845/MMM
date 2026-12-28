import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// 여기 설정이 사실상 제일 중요함 일종의 컨피그 클래스?? ini??
// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    host: '0.0.0.0',
    strictPort: true,
    proxy: {
      '/mmm': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/mmm/, '')
      }
    }
  }
})
