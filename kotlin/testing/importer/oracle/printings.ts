// The spell a name finds among several printings, read through the spell schema with its defaults: each name of
// `printings.content.json` looked up, its ids in the order written, and what the lookup gives (null for none).
import { readFileSync, writeFileSync } from "node:fs";
import { spellLookup } from "./plugins/systems/dnd5.5e/core/import/monster-spells.ts";
const dir = process.argv[2];
const content: { id: string }[] = JSON.parse(readFileSync(`${dir}/printings.content.json`, "utf8"));
const spells = spellLookup(content.map((entry) => entry.id), (id) => content.find((entry) => entry.id === id))!;
const names = ["Ash Lance", "ASH  lance!", "Cinder Veil", "Quiet Hum", "Ember Squall", "Stray Key", "Nothing Here", "Lone Feat", "Odd Cost", "Even Cost", "Endless Hum", "Long Wait", "Ninth Bell", "Half Step", "Bad Class", "Numbered Name", "Shy Rite"];
writeFileSync(`${dir}/printings.json`, JSON.stringify(Object.fromEntries(names.map((name) => [name, spells(name) ?? null])), null, 2) + "\n");
