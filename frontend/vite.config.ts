import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: Number(process.env.FRONTEND_INTERNAL_PORT ?? process.env.FRONTEND_PORT ?? 5173),
    hmr: {
      clientPort: Number(process.env.VITE_HMR_CLIENT_PORT ?? process.env.FRONTEND_PORT ?? 5173),
    },
  },
});
