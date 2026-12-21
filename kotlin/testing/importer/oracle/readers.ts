import { readFileSync, writeFileSync } from "node:fs";
import { parseSave, parseAttackForFixtures } from "./plugins/systems/dnd5.5e/core/import/monsters.ts";
const dir = process.argv[2];
for (const [file, fn] of [["saves", parseSave], ["attacks", parseAttackForFixtures]] as const) {
  const entries: Record<string, string> = JSON.parse(readFileSync(`${dir}/${file}.json`, "utf8"));
  const out: Record<string, unknown> = {};
  for (const [name, text] of Object.entries(entries)) {
    const left: string[] = [];
    const read = fn(text, left);
    out[name] = { out: read ?? null, left };
  }
  writeFileSync(`${dir}/${file}.read.json`, JSON.stringify(out, null, 2) + "\n");
}
