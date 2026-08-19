import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import path from 'node:path';

/**
 * The frontend never hard-codes the backend's address. It always calls the
 * relative path `/api/...`, and the dev server proxies that to the Spring Boot
 * application at `VITE_BACKEND_ORIGIN`.
 *
 * Two things fall out of that. Moving the backend to another port is a one-line
 * change in `.env.local` instead of an edit across the service layer, and the
 * browser only ever sees same-origin requests, so CORS and cookie policy never
 * come into it during development.
 */
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const backendOrigin = env.VITE_BACKEND_ORIGIN ?? 'http://localhost:8080';

  return {
    plugins: [react(), tailwindcss()],

    resolve: {
      alias: {
        '@': path.resolve(import.meta.dirname, './src'),
      },
    },

    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        '/api': {
          target: backendOrigin,
          changeOrigin: true,
        },
      },
    },

    build: {
      rolldownOptions: {
        output: {
          /**
           * Split the heavyweight dependencies out of the application chunk.
           * Recharts alone is most of the bundle and is only needed on a dashboard,
           * so isolating it keeps the login screen — the first thing anyone
           * loads — small, and lets both stay cached across deploys.
           *
           * Rolldown takes a function here rather than a name-to-modules map.
           */
          manualChunks: (moduleId: string) => {
            if (moduleId.includes('node_modules/recharts') || moduleId.includes('node_modules/d3-')) {
              return 'charts';
            }
            if (moduleId.includes('node_modules')) {
              return 'vendor';
            }
            return null;
          },
        },
      },
    },

    test: {
      globals: true,
      environment: 'jsdom',
      // The default `forks` pool fails to hand off to its workers when the project
      // path contains spaces, as this one does; threads are unaffected.
      pool: 'threads',
      testTimeout: 20_000,
      hookTimeout: 20_000,
      setupFiles: './src/test/setup.ts',
      css: false,
      coverage: {
        provider: 'v8',
        reporter: ['text', 'html'],
        include: ['src/**/*.{ts,tsx}'],
        exclude: ['src/**/*.test.{ts,tsx}', 'src/test/**', 'src/main.tsx', 'src/vite-env.d.ts'],
      },
    },
  };
});
