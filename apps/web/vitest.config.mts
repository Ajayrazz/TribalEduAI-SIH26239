import { defineConfig } from "vitest/config";

export default defineConfig({
  // Vite 8 resolves tsconfig "paths" natively and compiles JSX with oxc (automatic runtime).
  resolve: { tsconfigPaths: true },
  oxc: { jsx: { runtime: "automatic" } },
  test: {
    environment: "jsdom",
    include: ["src/**/*.test.{ts,tsx}"],
  },
});
