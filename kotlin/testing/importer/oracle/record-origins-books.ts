import { systems } from "./app/systems.ts";
import { loadRun, scanPlugins } from "./engine/run/loader.ts";
import { createNodeStorage } from "./engine/platform/node/storage.ts";
import { parseSpeciesFromHtml, parseSpeciesTraits, parseBackgroundsFromHtml, parseFeatsFromHtml, parseFeatFeatures } from "./plugins/systems/dnd5.5e/core/import/origins.ts";
import { readFileSync, readdirSync, writeFileSync } from "node:fs";
import { stringify } from "yaml";
// Each saved page read by the origin parsers, with srd52's content ids as `parse` loads them by default: the reads
// and each entry's YAML, as JSON lines (<out>), one line a page and parser.
const [pages, out] = [process.argv[2]!, process.argv[3]!];
const storage = await createNodeStorage(process.cwd());
const loaded = await loadRun(storage, await scanPlugins(storage, ["plugins"]), systems, ["srd52"]);
if (!loaded.ok) throw new Error("load");
const ids = loaded.registry.contentIds();
const parsers = {
  species: (html: string, id: string) => parseSpeciesFromHtml(html, id),
  speciesTraits: (html: string, id: string) => parseSpeciesTraits(html, id),
  backgrounds: (html: string, id: string) => parseBackgroundsFromHtml(html, id, ids),
  feats: (html: string, id: string) => parseFeatsFromHtml(html, id),
  featFeatures: (html: string, id: string) => parseFeatFeatures(html, id),
};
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
writeFileSync(`${out}.ids.json`, JSON.stringify(ids));
