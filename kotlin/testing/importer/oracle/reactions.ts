import { reactionOf } from "./plugins/systems/dnd5.5e/core/import/monster-reactions.ts";
import { readFileSync } from "node:fs";
const dir = process.argv[2];
const entries: Record<string, string> = JSON.parse(readFileSync(`${dir}/entries.json`, "utf8"));
const saves: { contains: string; left: string[]; result: unknown }[] = JSON.parse(readFileSync(`${dir}/saves.json`, "utf8"));
const save = (text: string, left: string[]) => {
  const found = saves.find((item) => text.includes(item.contains));
  if (!found) return null;
  left.push(...found.left);
  return found.result as never;
};
const out: Record<string, unknown> = {};
for (const [name, text] of Object.entries(entries)) out[name] = reactionOf(text, save) ?? null;
process.stdout.write(JSON.stringify(out, null, 2) + "\n");
