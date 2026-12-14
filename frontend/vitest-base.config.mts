import { defineConfig } from 'vitest/config';

// Read by `ng test` (`runnerConfig` in angular.json); the Angular builder sets everything else.
export default defineConfig({
  test: {
    // The first test of a page spec loads its lazy route and Angular Material; with every spec
    // file running in parallel that can pass the default 5 s on a busy machine or CI runner.
    testTimeout: 15_000,
  },
});
