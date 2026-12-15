import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
// 前端开发服务器，通过代理将 /api 请求转发到 Spring Boot 后端 (8080)
export default defineConfig({
    plugins: [vue()],
    server: {
        port: 5173,
        proxy: {
            '/api': {
                target: 'http://localhost:8080',
                changeOrigin: true
            }
        }
    },
    build: {
        // 生产构建产物直接输出到 Spring Boot 的静态资源目录
        outDir: '../src/main/resources/static',
        emptyOutDir: true
    }
});
