import { parseEquipmentFromHtml } from "./plugins/systems/dnd5.5e/core/import/equipment.ts";
import { parseMagicItemsFromHtml } from "./plugins/systems/dnd5.5e/core/import/magic-items.ts";
import { readFileSync, readdirSync, writeFileSync } from "node:fs";
import { stringify } from "yaml";
// Each saved page read by the equipment and magic item parsers: the reads and each entry's YAML, as JSON lines
// (<out>), one line a page and parser.
const [pages, out] = [process.argv[2]!, process.argv[3]!];
const parsers = { equipment: parseEquipmentFromHtml, magicItems: parseMagicItemsFromHtml };
const lines: string[] = [];
for (const file of readdirSync(pages).filter((name) => name.endsWith(".html")).sort()) {
  const id = file.replace(/\.html$/, "");
  const html = readFileSync(`${pages}/${file}`, "utf8");
  for (const [parser, parse] of Object.entries(parsers)) {
    const read = parse(html, id);
    lines.push(JSON.stringify({ page: id, parser, read, yaml: read.map((item) => stringify(item.entry)) }));
  }
}
writeFileSync(out, lines.join("\n") + "\n");
