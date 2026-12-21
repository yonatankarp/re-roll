import { parseDuration, splitSpells } from "./plugins/systems/dnd5.5e/core/import/spells.ts";
import { readFileSync, writeFileSync } from "node:fs";
// The spell split over invented texts, and the duration reader over invented Duration lines: <dir>/<file>.read.json.
const dir = process.argv[2];
const read = (name: string): Record<string, string> => JSON.parse(readFileSync(`${dir}/${name}.json`, "utf8"));
const each = (name: string, reader: (text: string) => unknown) =>
  writeFileSync(`${dir}/${name}.read.json`, JSON.stringify(Object.fromEntries(Object.entries(read(name)).map(([key, text]) => [key, reader(text)])), null, 2) + "\n");
each("durations", parseDuration);
each("entries", splitSpells);
