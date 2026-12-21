import { systems } from "./app/systems.ts";
import { loadRun, scanPlugins } from "./engine/run/loader.ts";
import { createNodeStorage } from "./engine/platform/node/storage.ts";
import { parseMonstersFromHtml } from "./plugins/systems/dnd5.5e/core/import/monsters.ts";
import { readFileSync, readdirSync, writeFileSync } from "node:fs";
import { stringify } from "yaml";
const [pages, outDir] = [process.argv[2]!, process.argv[3]!];
const storage = await createNodeStorage(process.cwd());
const catalog = await scanPlugins(storage, ["plugins"]);
const loaded = await loadRun(storage, catalog, systems, ["srd52"]);
if (!loaded.ok) throw new Error("load");
for (const file of readdirSync(pages).filter((f) => f.endsWith(".html")).sort()) {
  process.env.REC = `${outDir}/${file.replace(/\.html$/, "")}.calls.jsonl`;
  writeFileSync(process.env.REC, "");
  const parsed = parseMonstersFromHtml(readFileSync(`${pages}/${file}`, "utf8"), file.replace(/\.html$/, ""), loaded.registry.contentIds(), (id) => loaded.registry.content(id));
  writeFileSync(`${outDir}/${file.replace(/\.html$/, "")}.monsters.json`, JSON.stringify(parsed, null, 2) + "\n");
  writeFileSync(`${outDir}/${file.replace(/\.html$/, "")}.monsters.yaml.json`, JSON.stringify(parsed.map((p) => stringify(p.entry))) + "\n");
  console.log(file, parsed.length);
}
