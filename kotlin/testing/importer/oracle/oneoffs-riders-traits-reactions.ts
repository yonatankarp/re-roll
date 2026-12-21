import { riderEffects, eitherEffects, oneOffTrait, oneOffReaction } from "./plugins/systems/dnd5.5e/core/import/monster-oneoffs.ts";
import { readFileSync, writeFileSync } from "node:fs";
const dir = process.argv[2];
const read = (name: string) => JSON.parse(readFileSync(`${dir}/${name}`, "utf8"));
const riders: Record<string, string> = read("riders.json");
const out: Record<string, unknown> = {};
for (const [name, text] of Object.entries(riders)) out[name] = { riders: riderEffects(text), either: eitherEffects(text) };
writeFileSync(`${dir}/riders.read.json`, JSON.stringify(out, null, 2) + "\n");
for (const [file, fn] of [["traits", oneOffTrait], ["reactions", oneOffReaction]] as const) {
  const entries: Record<string, [string, string]> = read(`${file}.json`);
  const res: Record<string, unknown> = {};
  for (const [name, [label, text]] of Object.entries(entries)) res[name] = fn(label, text) ?? null;
  writeFileSync(`${dir}/${file}.read.json`, JSON.stringify(res, null, 2) + "\n");
}
