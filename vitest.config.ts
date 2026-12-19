import { configDefaults, defineConfig } from "vitest/config";

// unit: the suite over shipped content. books: the same suite with books/ required and loaded.
export default defineConfig({
  test: {
    exclude: [...configDefaults.exclude, ".claude/**"],
    testTimeout: 60_000, // content over a real loopback server is slow when the machine is busy
    // A beforeAll that loads books took over the 10 s default beside the rest of test:books (2026-12-03).
    hookTimeout: 60_000,
    setupFiles: ["tests/setup.ts"],
    projects: [
      {
        extends: true,
        test: { name: "unit", env: { RE_ROLL_ROOTS: "plugins" } },
      },
      // npm run test:books: the unit suite with books/ loaded, so the book-gated tests run (the books repo's CI).
      {
        extends: true,
        test: {
          name: "books",
          env: { RE_ROLL_ROOTS: "plugins,books", RE_ROLL_BOOKS: "1" },
          // Short failure messages and diffs, so a failing assertion can't print a page of book text into a log.
          chaiConfig: { truncateThreshold: 80 },
          diff: { expand: false, truncateThreshold: 20 },
        },
      },
    ],
  },
});
