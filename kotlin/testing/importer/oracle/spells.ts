import { castActions, nothingToCast, spellcastingActions, spellcastingItems, spellLookup } from "./plugins/systems/dnd5.5e/core/import/monster-spells.ts";
import { readFileSync, writeFileSync } from "node:fs";
const dir = process.argv[2];
const read = (name: string) => JSON.parse(readFileSync(`${dir}/${name}`, "utf8"));
const content: { id: string }[] = read("spell-content.json");
const spells = spellLookup(content.map((spell) => spell.id), (id) => content.find((spell) => spell.id === id))!;
const cases: Record<string, { kind: string; text: string; use: never; caster: never }> = read("casts.json");
const g = globalThis as { __ruleCalls?: unknown[] };
g.__ruleCalls = [];
const out: Record<string, unknown> = {};
for (const [name, c] of Object.entries(cases)) {
  const notes: string[] = [];
  if (c.kind === "nothing") {
    out[name] = { nothing: nothingToCast(spellcastingItems(c.text), spells) };
  } else {
    const actions = c.kind === "cast" ? castActions(c.text, c.use, c.caster, spells, notes) : spellcastingActions(c.text, (c.use as { cost: never }).cost, c.caster, spells, notes);
    out[name] = { actions, notes };
  }
}
writeFileSync(`${dir}/casts.read.json`, JSON.stringify(out, null, 2) + "\n");
writeFileSync(`${dir}/casts.rules.json`, JSON.stringify(g.__ruleCalls, null, 2) + "\n");
