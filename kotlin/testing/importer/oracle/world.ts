// The world step's expected output: each drafting case of ../world/drafts/cases.json drafted, and the old
// `import-world` command run over a copy of ../world/command/before/content as a scratch folder's `books`, its output
// tree and lines kept; then run again over what it left, that tree and its lines kept as the second run's.
//   node world.ts <the world fixture folder> <scratch folder>
import { spawnSync } from "node:child_process";
import { cpSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import type { Status, Verdict } from "./engine/tools/coverage.ts";
import { draftWorld } from "./engine/tools/world.ts";

interface Case {
  readonly book: string;
  readonly source: string;
  readonly taken: string[];
  readonly more?: Record<string, string>;
  readonly world?: string;
  readonly verdicts: { level: number; text: string; status: Status; kind: string; entity?: string }[];
}

const [folder = "", scratch = ""] = process.argv.slice(2).map((path) => resolve(path));
const cases = JSON.parse(readFileSync(`${folder}/drafts/cases.json`, "utf8")) as Case[];
const recorded = cases.map((item) =>
  draftWorld(
    item.book,
    item.source,
    item.verdicts.map(
      ({ level, text, status, kind, entity }): Verdict => ({
        heading: { id: `${item.book}/0001-x#${text}`, book: item.book, file: "0001-x.md", level, text, body: `About ${text}.` },
        status,
        kind,
        ...(entity ? { entity } : {}),
      }),
    ),
    new Set(item.taken),
    item.more ?? {},
    item.world ?? item.book,
  ),
);
writeFileSync(`${folder}/drafts/recorded.json`, `${JSON.stringify(recorded, null, 2)}\n`);

rmSync(scratch, { recursive: true, force: true });
mkdirSync(scratch, { recursive: true });
cpSync(`${folder}/command/before/content`, `${scratch}/books`, { recursive: true });
for (const [kept, name] of [
  ["", "after"],
  ["second-", "second"],
]) {
  const run = spawnSync(process.execPath, [resolve("app/cli/import-world.ts")], { cwd: scratch, encoding: "utf8" });
  writeFileSync(`${folder}/command/${kept}out.txt`, run.stdout);
  writeFileSync(`${folder}/command/${kept}err.txt`, run.stderr);
  rmSync(`${folder}/command/${name}`, { recursive: true, force: true });
  cpSync(`${scratch}/books`, `${folder}/command/${name}/content`, { recursive: true });
  if (run.status !== 0) throw new Error(`import-world exited ${String(run.status)}`);
}
