import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,

    // 👇 新增：文件监听配置，解决修改代码不自动热更新的问题
    watch: {
      usePolling: true, // 开启轮询
      interval: 100     // 每 100 毫秒检测一次文件变动
    },

    proxy: {
      // 1. 代理所有 API 请求
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // 2. 代理所有的图片/文件请求到后端
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
        // 注意：这里不需要 rewrite，因为后端确实需要 /uploads 这个前缀来触发静态资源映射
      }
    }
  }
})