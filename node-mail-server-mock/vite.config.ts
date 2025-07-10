import { defineConfig } from 'vite';

export default defineConfig({
  build: {
    target: 'node14',
    outDir: 'dist',
    lib: {
      entry: 'src/index.ts',
      formats: ['cjs'],
      fileName: 'index'
    },
    rollupOptions: {
      external: ['express', 'cors', 'helmet', 'morgan']
    }
  },
  server: {
    port: 3000,
    host: 'localhost'
  }
});