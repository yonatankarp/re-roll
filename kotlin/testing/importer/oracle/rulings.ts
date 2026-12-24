// The rulings index over invented entities and headings: what each question of `cases.json` names (mentions), what
// each ruling of its compendium rules on (subjectsOf, with a bookOf that knows its `books` by title and calls any other
// top heading the compendium's own), and each case's index as the rulings.json files import-world writes.
//   node rulings.ts <cases.json> <recorded.json>
import { readFileSync, writeFileSync } from "node:fs";
import { type Entity, type Verdict, indexEntities } from "./engine/tools/coverage.ts";
import { type BookRef, type Glossary, mentions, rulingIndex, subjectsOf } from "./engine/tools/rulings.ts";

type Written = { terms?: string[]; kinds?: string[]; lower?: string[]; words?: string[] };
type Shown = { id: string; book: string; file: string; level: number; text: string; entity?: string; status?: Verdict["status"] };
const [casesFile, out] = process.argv.slice(2) as [string, string];
const cases: {
  entities: { id: string; name: string; edition?: string; lore?: boolean }[];
  mentions: { name: string; text: string; edition: string; glossary?: Written; fresh?: boolean }[];
  subjects: {
    books: Record<string, BookRef | null>;
    verdicts: [number, string, Verdict["status"], string, string?][];
    cases: { name: string; at: number; glossary?: Written }[];
  };
  index: { name: string; rulings: Pick<Entity, "plugin" | "library" | "about">[]; verdicts: Shown[]; same?: Record<string, string[]> }[];
} = JSON.parse(readFileSync(casesFile, "utf8"));

const indexed = () => indexEntities(
  cases.entities.map(({ id, name, edition, lore }) => ({
    id,
    plugin: id.slice(0, id.indexOf(":")),
    kind: /:([^/]+)\//.exec(id)?.[1] ?? "",
    name,
    edition: edition ?? "new",
    library: [],
    about: [],
    ...(lore ? { lore } : {}),
  })),
);
// A fresh case reads an index no case before it has read: the old finder cached term names per index.
const index = indexed();
const glossaryOf = (written: Written = {}): Glossary => ({
  ...(written.terms ? { terms: new Set(written.terms) } : {}),
  ...(written.kinds ? { kinds: new Set(written.kinds) } : {}),
  ...(written.lower ? { lower: new Set(written.lower) } : {}),
  ...(written.words ? { words: new Set(written.words) } : {}),
});
const verdicts: Verdict[] = cases.subjects.verdicts.map(([level, text, status, kind, entity]) => ({
  heading: { id: `sa/0001-x#${text}`, book: "sa", file: "0001-x.md", level, text, body: `On ${text}.` },
  status,
  kind,
  ...(entity ? { entity } : {}),
}));
const bookOf = (title: string) => (title in cases.subjects.books ? cases.subjects.books[title] : undefined);

const recorded = {
  mentions: Object.fromEntries(
    cases.mentions.map((c) => [c.name, mentions(c.fresh ? indexed() : index, c.text, c.edition, glossaryOf(c.glossary))]),
  ),
  subjects: Object.fromEntries(
    cases.subjects.cases.map((c) => [c.name, subjectsOf(verdicts, c.at, "new", index, bookOf, glossaryOf(c.glossary))]),
  ),
  index: Object.fromEntries(
    cases.index.map((c) => {
      const all: Verdict[] = [
        ...verdicts,
        ...c.verdicts.map(({ id, book, file, level, text, entity, status }) => ({
          heading: { id, book, file, level, text, body: "" },
          status: status ?? (entity ? "linked" : "structural"),
          kind: entity ? (/:([^/]+)\//.exec(entity)?.[1] ?? "") : status === "missing" ? "unclassified" : "structural",
          ...(entity ? { entity } : {}),
        })),
      ];
      const same = (id: string) => c.same?.[id] ?? [];
      const files = [...rulingIndex(c.rulings, all, same)].map(([book, sections]) => [
        book,
        `${JSON.stringify({ rulings: sections }, null, 2)}\n`,
      ]);
      return [c.name, Object.fromEntries(files)];
    }),
  ),
};
writeFileSync(out, `${JSON.stringify(recorded, null, 2)}\n`);
