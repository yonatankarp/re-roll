import { parseSpeciesFromHtml, parseSpeciesTraits, parseBackgroundsFromHtml, parseFeatsFromHtml, parseFeatFeatures } from "./plugins/systems/dnd5.5e/core/import/origins.ts";
import { readFileSync, writeFileSync } from "node:fs";
import { stringify } from "yaml";
// The origin parsers over an invented page, with invented known ids: <dir>/<parser>.json, and every entry's YAML.
const [page, dir] = [process.argv[2]!, process.argv[3]!];
const html = readFileSync(page, "utf8");
const ids: string[] = JSON.parse(readFileSync(`${dir}/known-ids.json`, "utf8"));
const reads = {
  species: parseSpeciesFromHtml(html, "ember-origins"),
  "species-traits": parseSpeciesTraits(html, "ember-origins"),
  backgrounds: parseBackgroundsFromHtml(html, "ember-origins", ids),
  feats: parseFeatsFromHtml(html, "ember-origins"),
  "feat-features": parseFeatFeatures(html, "ember-origins"),
};
for (const [name, read] of Object.entries(reads)) {
  writeFileSync(`${dir}/${name}.json`, JSON.stringify(read, null, 2) + "\n");
  writeFileSync(`${dir}/${name}.yaml`, read.map((item) => stringify(item.entry)).join("---\n"));
}
