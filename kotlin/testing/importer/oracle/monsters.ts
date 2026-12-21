import { parseMonstersFromHtml } from "./plugins/systems/dnd5.5e/core/import/monsters.ts";
import { readFileSync, writeFileSync, rmSync } from "node:fs";
import { stringify } from "yaml";
// A page's stat blocks read with the invented spells of a content file. Writes the reads to <out>, each entry's YAML
// to <out>.yaml, and every call the spells made into the content and the rules to <out>.rules.json, gathered by the
// instrumented parser through REC.
const [page, spells, out] = [process.argv[2]!, process.argv[3]!, process.argv[4]!];
const content: { id: string }[] = JSON.parse(readFileSync(spells, "utf8"));
const trace = `${out}.trace.jsonl`;
writeFileSync(trace, "");
process.env.REC = trace;
const parsed = parseMonstersFromHtml(readFileSync(page, "utf8"), "ember-bestiary", content.map((spell) => spell.id), (id) => content.find((spell) => spell.id === id));
delete process.env.REC;
const calls = readFileSync(trace, "utf8").split("\n").filter(Boolean).map((line) => JSON.parse(line))
  .filter((record) => record.fn === "parseBlock").flatMap((record) => record.calls);
rmSync(trace);
writeFileSync(out, JSON.stringify(parsed, null, 2) + "\n");
writeFileSync(out.replace(/\.json$/, ".yaml"), parsed.map((p) => stringify(p.entry)).join("---\n"));
writeFileSync(out.replace(/\.json$/, ".rules.json"), JSON.stringify(calls, null, 2) + "\n");
