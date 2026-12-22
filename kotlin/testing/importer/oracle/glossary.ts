// The glossary command over a made-up books folder: the scan import.ts's `glossary` makes, with the books, folders and
// terms of `terms.json` in place of D&D's, through buildGlossary. Writes `<books>/library/glossary.json` and prints
// the summary line.
//   node glossary.ts <terms.json> <books folder>
import { readFile, readdir, writeFile } from "node:fs/promises";
import { parse } from "yaml";
import { type GlossaryEntity, buildGlossary } from "./engine/tools/glossary.ts";

const [termsFile, root] = process.argv.slice(2);
const input: {
  system: string;
  books: string[];
  folders: string[];
  terms: { id: string; entity: string; books?: string[] }[];
} = JSON.parse(await readFile(termsFile!, "utf8"));
const entities: GlossaryEntity[] = [];
const sources = new Set([...input.books, ...input.terms.flatMap((term) => term.books ?? [])]);
for (const book of sources) {
  for (const folder of input.folders) {
    const dir = `${root}/rules/${book}/${folder}`;
    const names = await readdir(dir).catch(() => []);
    for (const name of names.filter((item) => item.endsWith(".yaml"))) {
      const raw: unknown = parse(await readFile(`${dir}/${name}`, "utf8"));
      for (const item of Array.isArray(raw) ? raw : [raw]) {
        const entry = item as { id?: unknown; library?: unknown } | null;
        if (typeof entry?.id !== "string") continue;
        const library = Array.isArray(entry.library) ? entry.library.filter((id) => typeof id === "string") : [];
        entities.push({ id: entry.id, file: `${folder}/${name}`, library });
      }
    }
  }
}
const glossary = buildGlossary(input.system, input.terms, input.books, entities);
await writeFile(`${root}/library/glossary.json`, `${JSON.stringify(glossary, null, 2)}\n`);
const books = new Set(Object.values(glossary.terms).map((at) => at.book));
console.log(
  `glossary: ${String(Object.keys(glossary.terms).length)} terms from ${[...books].join(", ")}; none for ${glossary.missing.join(", ") || "-"}`,
);
