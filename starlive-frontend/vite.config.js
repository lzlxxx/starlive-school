import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 8080,
    proxy: {
      '/api/user': {
        target: 'http://localhost:10081',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/api/video': {
        target: 'http://localhost:10087',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/video': {
        target: 'http://localhost:10087',
        changeOrigin: true
      },
      '/api/files': {
        target: 'http://localhost:10087',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/api/comments': {
        target: 'http://localhost:10087',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/comments': {
        target: 'http://localhost:10087',
        changeOrigin: true
      },
      '/api/star-live': {
        target: 'http://localhost:10087',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/api/event': {
        target: 'http://localhost:9898',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/event': {
        target: 'http://localhost:9898',
        changeOrigin: true
      },
      '/api/function': {
        target: 'http://localhost:10083',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },

      '/ws': {
        target: 'ws://localhost:8087',
        ws: true,
        changeOrigin: true
      }
    }
  }
})

