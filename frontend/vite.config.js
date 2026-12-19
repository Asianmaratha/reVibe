import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The Vite dev server forwards /api and /uploads to Spring Boot (port 8080).
// Because the browser only ever talks to localhost:5173, cookies are same-origin and CORS is not needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: false },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: false },
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.js',
    css: false,
  },
});
