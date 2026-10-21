import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Geliştirme: npm run dev  -> http://localhost:5173, /api istekleri Spring Boot'a (8080) yönlenir.
// Üretim: npm run build -> dist/ klasörünü Nginx sunar, /api'yi yine Nginx Spring'e yönlendirir.
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } },
});
