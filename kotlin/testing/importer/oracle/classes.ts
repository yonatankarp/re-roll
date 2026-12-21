import { parseClassesFromHtml, parseSubclassesFromHtml, parseFeaturesFromHtml } from "./plugins/systems/dnd5.5e/core/import/classes.ts";
import { readFileSync, writeFileSync } from "node:fs";
import { basename } from "node:path";
import { stringify } from "yaml";
// The class parsers over invented pages, with invented known ids and with none: <dir>/<page>.<parser>.json, and every
// entry's YAML.
const [dir, ...pages] = process.argv.slice(2) as [string, ...string[]];
const ids: string[] = JSON.parse(readFileSync(`${dir}/known-ids.json`, "utf8"));
for (const page of pages) {
  const id = basename(page, ".html");
  const html = readFileSync(page, "utf8");
  const reads = {
    classes: parseClassesFromHtml(html, id, ids),
    "classes-no-ids": parseClassesFromHtml(html, id),
    subclasses: parseSubclassesFromHtml(html, id, ids),
    "subclasses-no-ids": parseSubclassesFromHtml(html, id),
    features: parseFeaturesFromHtml(html, id),
  };
  for (const [name, read] of Object.entries(reads)) {
    writeFileSync(`${dir}/${id}.${name}.json`, JSON.stringify(read, null, 2) + "\n");
    writeFileSync(`${dir}/${id}.${name}.yaml`, read.map((item) => stringify(item.entry)).join("---\n"));
  }
}
