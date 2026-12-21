import { traitPassive, areaTraitForFixtures } from "./plugins/systems/dnd5.5e/core/import/monsters.ts";
import { readFileSync, writeFileSync } from "node:fs";
const dir = process.argv[2];
const traits: Record<string, [string, string]> = JSON.parse(readFileSync(`${dir}/traits.json`, "utf8"));
const out: Record<string, unknown> = {};
for (const [name, [label, text]] of Object.entries(traits)) {
  const left: string[] = [];
  const area = areaTraitForFixtures(label, text, left);
  out[name] = { area: area ?? null, left, passive: traitPassive(label, text) ?? null };
}
writeFileSync(`${dir}/traits.read.json`, JSON.stringify(out, null, 2) + "\n");
