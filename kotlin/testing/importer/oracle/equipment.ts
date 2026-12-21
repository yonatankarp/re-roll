import { parseEquipmentFromHtml } from "./plugins/systems/dnd5.5e/core/import/equipment.ts";
import { parseMagicItemsFromHtml } from "./plugins/systems/dnd5.5e/core/import/magic-items.ts";
import { readFileSync, writeFileSync } from "node:fs";
import { basename } from "node:path";
import { stringify } from "yaml";
// The equipment and magic item parsers over invented pages, each page with the parser its name says after a colon
// (<page.html>:equipment or <page.html>:magic-items): <dir>/<page>.<parser>.json, and every entry's YAML.
const [dir, ...pages] = process.argv.slice(2) as [string, ...string[]];
const parsers = { equipment: parseEquipmentFromHtml, "magic-items": parseMagicItemsFromHtml };
for (const arg of pages) {
  const [page, parser] = arg.split(":") as [string, keyof typeof parsers];
  const id = basename(page, ".html");
  const read = parsers[parser](readFileSync(page, "utf8"), id);
  writeFileSync(`${dir}/${id}.${parser}.json`, JSON.stringify(read, null, 2) + "\n");
  writeFileSync(`${dir}/${id}.${parser}.yaml`, read.map((item) => stringify(item.entry)).join("---\n"));
}
