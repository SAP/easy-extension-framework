import { defineConfig } from 'vitest/config';

export default defineConfig({
  // Disable oxc (Vitest 4 default) so esbuild handles TypeScript.
  // Required to configure experimentalDecorators for Angular services.
  oxc: false,
  esbuild: {
    // Use TypeScript experimental decorators (not TC39) so esbuild keeps
    // imports at the top of the output — required for Vitest's vi.mock hoisting
    tsconfigRaw: {
      compilerOptions: {
        experimentalDecorators: true,
        useDefineForClassFields: false,
      },
    },
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: ['./vitest.setup.ts'],
    include: ['src/**/*.test.{js,ts}'],
    reporters: ['verbose', './vitest-summary-reporter'],
    coverage: {
      provider: 'v8',
      reporter: ['text', 'json', 'html'],
      exclude: [
        'node_modules/',
        'vitest.setup.ts',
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
