import {
  parseBastionsFromHtml,
  parseBudgetsFromHtml,
  parseHazardsFromHtml,
  parseLookupsFromHtml,
  parsePoisonsFromHtml,
  parseTablesFromHtml,
  parseTrapsFromHtml,
} from "./plugins/systems/dnd5.5e/core/import/tables.ts";
import { readFileSync, writeFileSync } from "node:fs";
import { basename } from "node:path";
import { stringify } from "yaml";
// Every table parser over invented pages: <dir>/<page>.<parser>.json, and every entry's YAML.
const parsers = {
  tables: parseTablesFromHtml,
  lookups: parseLookupsFromHtml,
  bastions: parseBastionsFromHtml,
  traps: parseTrapsFromHtml,
  hazards: parseHazardsFromHtml,
  poisons: parsePoisonsFromHtml,
  budgets: parseBudgetsFromHtml,
};
const [dir, ...pages] = process.argv.slice(2) as [string, ...string[]];
for (const page of pages) {
  const id = basename(page, ".html");
  for (const [name, parse] of Object.entries(parsers)) {
    const read = parse(readFileSync(page, "utf8"), id);
    writeFileSync(`${dir}/${id}.${name}.json`, JSON.stringify(read, null, 2) + "\n");
    writeFileSync(`${dir}/${id}.${name}.yaml`, read.map((item) => stringify(item.entry)).join("---\n"));
  }
}
