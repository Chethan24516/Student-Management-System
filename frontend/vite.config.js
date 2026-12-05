import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Phone cameras only work on https (or localhost). Run `npm run dev:https` to scan from a phone on your Wi-Fi.
export default defineConfig(async ({ mode }) => {
  const plugins = [react()];
  if (process.env.HTTPS || mode === 'https') plugins.push((await import('@vitejs/plugin-basic-ssl')).default());
  return {
    plugins,
    server: { host: true, port: 5173, proxy: { '/api': 'http://localhost:8080' } },
  };
});
