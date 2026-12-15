import '@testing-library/jest-dom';

(globalThis as any).hac = {
  global: {
    notify: vi.fn(),
    error: vi.fn(),
  },
};
