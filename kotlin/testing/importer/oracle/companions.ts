import { parseCompanionsFromHtml } from "./plugins/systems/dnd5.5e/core/import/companions.ts";
import { readFileSync, writeFileSync } from "node:fs";
import { basename } from "node:path";
import { stringify } from "yaml";
// The companion parser over invented pages: <dir>/<page>.companions.json, and every entry's YAML.
const [dir, ...pages] = process.argv.slice(2) as [string, ...string[]];
for (const page of pages) {
  const id = basename(page, ".html");
  const read = parseCompanionsFromHtml(readFileSync(page, "utf8"), id);
  writeFileSync(`${dir}/${id}.companions.json`, JSON.stringify(read, null, 2) + "\n");
  writeFileSync(`${dir}/${id}.companions.yaml`, read.map((item) => stringify(item.entry)).join("---\n"));
}
