#!/usr/bin/env node
// Renders every ```mermaid block in docs/ and the repo-root *.md files with mermaid-cli and fails on any syntax error.
// Usage: node scripts/check-mermaid.mjs [--out <dir>]   (needs `npx @mermaid-js/mermaid-cli`; set PUPPETEER_EXECUTABLE_PATH to reuse a local Chrome)
import { execFileSync } from "node:child_process";
import { mkdtempSync, readdirSync, readFileSync, statSync, writeFileSync, existsSync } from "node:fs";
import { join, relative } from "node:path";
import { tmpdir } from "node:os";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("..", import.meta.url));
const outArg = process.argv.indexOf("--out");
const outDir = outArg > 0 ? process.argv[outArg + 1] : mkdtempSync(join(tmpdir(), "mermaid-"));
const files = [];
const walk = (d) => readdirSync(d).forEach((f) => {
  const p = join(d, f);
  if (statSync(p).isDirectory()) { if (!["node_modules", "files"].includes(f)) walk(p); }
  else if (p.endsWith(".md")) files.push(p);
});
walk(join(root, "docs"));
readdirSync(root).filter((f) => f.endsWith(".md")).forEach((f) => files.push(join(root, f)));

const puppeteerCfg = join(outDir, "puppeteer.json");
writeFileSync(puppeteerCfg, JSON.stringify({
  ...(process.env.PUPPETEER_EXECUTABLE_PATH ? { executablePath: process.env.PUPPETEER_EXECUTABLE_PATH } : {}),
  args: ["--no-sandbox"],
}));

let total = 0, failed = 0;
for (const file of files) {
  const blocks = [...readFileSync(file, "utf8").matchAll(/```mermaid\n([\s\S]*?)```/g)].map((m) => m[1]);
  blocks.forEach((src, i) => {
    total++;
    const name = `${relative(root, file).replace(/[\/.]/g, "_")}-${i + 1}`;
    const input = join(outDir, `${name}.mmd`);
    writeFileSync(input, src);
    try {
      execFileSync("npx", ["--yes", "@mermaid-js/mermaid-cli@11", "-q", "-p", puppeteerCfg, "-i", input, "-o", join(outDir, `${name}.svg`)],
        { stdio: ["ignore", "ignore", "pipe"] });
      if (!existsSync(join(outDir, `${name}.svg`))) throw new Error("no output");
      console.log(`OK    ${relative(root, file)} #${i + 1}`);
    } catch (e) {
      failed++;
      console.log(`FAIL  ${relative(root, file)} #${i + 1}\n${String(e.stderr || e.message).split("\n").slice(0, 8).join("\n")}`);
    }
  });
}
console.log(`\n${total - failed}/${total} Mermaid diagrams rendered${outArg > 0 ? ` → ${outDir}` : ""}`);
process.exit(failed ? 1 : 0);
