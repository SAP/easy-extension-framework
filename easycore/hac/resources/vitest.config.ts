import { defineConfig } from 'vitest/config';
import angular from '@analogjs/vite-plugin-angular';

export default defineConfig({
  plugins: [
    angular({ jit: true, tsconfig: './tsconfig.spec.json' }),
  ],
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./src/test-setup.ts', './vitest.setup.ts'],
    include: ['src/**/*.{spec,test}.{js,ts}'],
    reporters: ['verbose', './vitest-summary-reporter'],
    coverage: {
      provider: 'v8',
      reporter: ['text', 'json', 'html'],
      exclude: [
        'node_modules/',
        'vitest.setup.ts',
        'src/test-setup.ts',
        '**/*.d.ts',
        '**/*.config.*',
        '**/mockData/**',
        'src/types/**',
      ],
    },
  },
  resolve: {
    extensions: ['.ts', '.js', '.json'],
  },
});
