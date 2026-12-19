// Book manifest: everything a book's saved page holds, each heading, table row, run-in label and stat block, is an entity of
// the book, structural, or not played on purpose. A script with the books lists the items, from the page itself
// rather than the importer, in the private `<root>/coverage/<book>.manifest.yaml`. The book's coverage file
// says how to read them, in its `manifest` rules.
import { parse } from "yaml";
import { z } from "zod";
import { type Issue, zodIssues } from "../kernel/issues.ts";
import type { Storage } from "../kernel/storage.ts";
import {
  CoverageFileSchema,
  type CoverageReport,
  type Entity,
  type EntityIndex,
  STRUCTURAL,
  bookOf,
  indexEntities,
  matchHeading,
} from "./coverage.ts";

export const NOT_PLAYED = "not-played";

const WHAT = z.enum(["heading", "row", "runin", "statblock"]);

export const ManifestItemSchema = z.object({
  id: z.string(),
  what: WHAT,
  path: z.array(z.string()),
  name: z.string(),
  level: z.number().int().optional(),
  table: z.string().optional(),
});
export type ManifestItem = z.infer<typeof ManifestItemSchema>;

export const ManifestFileSchema = z.object({
  source: z.string(),
  items: z.array(ManifestItemSchema),
});

export const ManifestRuleSchema = z
  .strictObject({
    what: z.array(WHAT).optional(),
    path: z.string().optional(), // a case-insensitive regular expression over the headings above, joined by " > "
    table: z.string().optional(), // over a row's table caption
    name: z.string().optional(),
    level: z.array(z.number().int().min(1).max(6)).optional(),
    // "structural", "not-played", or the kind of entity the item names.
    is: z.string(),
    match: z.array(z.string()).optional(), // kinds to look in, when not only `is`
    // The entity's exact id after its kind, such as "{path1}-{name}": {name} is the item's name without a level
    // label or trailing group, {table} a row's table, {pathN} the Nth heading above it, all as id slugs.
    id: z.string().optional(), // with a ":", the whole id, as "mm:monster/{name}"
    // Other books or plugins whose entities count for this book's items, as an adventure's monsters from a bestiary.
    from: z.array(z.string()).optional(),
    reason: z.string().optional(), // why a not-played item isn't played
  })
  .refine((rule) => rule.is !== NOT_PLAYED || rule.reason !== undefined, {
    error: "a not-played rule says why",
  });
export type ManifestRule = z.infer<typeof ManifestRuleSchema>;

export const ManifestRulesSchema = z.strictObject({
  rules: z.array(ManifestRuleSchema).default([]),
  links: z.record(z.string(), z.array(z.string())).optional(), // item id -> entity ids
});

export type ItemStatus =
  "linked" | "structural" | "not-played" | "missing" | "unmapped";
export interface ItemVerdict {
  readonly item: ManifestItem;
  readonly status: ItemStatus;
  readonly kind: string; // the linked entity's kind, or the kind a rule says the item names
  readonly entity?: string;
}

const LEVEL = /^level\s*(\d+)\s*:\s*/i;
const bare = (name: string): string =>
  name.replace(LEVEL, "").replace(/\s*\([^)]*\)\s*$/, "");

// As the importer names ids: an apostrophe is a word break ("thief-s-reflexes").
const idSlug = (text: string): string =>
  text
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-|-$/g, "");

// The ids a rule's template names for an item.
export function templateIds(template: string, item: ManifestItem): string[] {
  const id = template.replace(
    /\{(name|table|path(\d+))\}/g,
    (_all, key: string, at?: string) =>
      idSlug(
        key === "name"
          ? bare(item.name)
          : key === "table"
            ? (item.table ?? "")
            : (item.path[Number(at)] ?? ""),
      ),
  );
  // A name the book repeats at a later level, as Improved Brutal Strike, ends in that level.
  const level = LEVEL.exec(item.name)?.[1];
  return level === undefined ? [id] : [`${id}-${level}`, id];
}

const test = (pattern: string | undefined, text: string): boolean =>
  pattern === undefined || new RegExp(pattern, "iu").test(text);

const applies = (rule: ManifestRule, item: ManifestItem): boolean =>
  (!rule.what || rule.what.includes(item.what)) &&
  (!rule.level ||
    (item.level !== undefined && rule.level.includes(item.level))) &&
  test(rule.path, item.path.join(" > ")) &&
  test(rule.table, item.table ?? "") &&
  test(rule.name, item.name);

// An explicit link, else the first rule that fits: an entity of the book among the rule's kinds, or what the rule
// says the item is. No rule: unmapped.
export function classifyItems(
  book: string,
  edition: string,
  items: readonly ManifestItem[],
  rules: z.infer<typeof ManifestRulesSchema>,
  index: EntityIndex,
): ItemVerdict[] {
  return items.map((item): ItemVerdict => {
    const linked = (entity: Entity): ItemVerdict => ({
      item,
      status: "linked",
      kind: entity.kind,
      entity: entity.id,
    });
    const named = (rules.links?.[item.id] ?? [])
      .map((id) => index.byId.get(id))
      .find((entity) => entity !== undefined);
    if (named) return linked(named);
    const rule = rules.rules.find((candidate) => applies(candidate, item));
    if (!rule) return { item, status: "unmapped", kind: "" };
    if (rule.is === STRUCTURAL || rule.is === NOT_PLAYED)
      return { item, status: rule.is, kind: rule.is };
    if (rule.id !== undefined) {
      const exact = templateIds(rule.id, item)
        .map((id) =>
          index.byId.get(id.includes(":") ? id : `${book}:${rule.is}/${id}`),
        )
        .find((entity) => entity !== undefined);
      return exact ? linked(exact) : { item, status: "missing", kind: rule.is };
    }
    const hit = matchHeading(index, item.name, {
      book,
      edition,
      kinds: rule.match ?? [rule.is],
      asked: true,
      adventure: null,
    });
    // Only the book's own entity counts, or one of the books the rule names: another's says nothing of this import.
    const counts = (entity: Entity) =>
      bookOf(entity) === book ||
      (rule.from ?? []).some(
        (other) => other === bookOf(entity) || other === entity.plugin,
      );
    return hit && counts(hit)
      ? linked(hit)
      : { item, status: "missing", kind: rule.is };
  });
}

export interface ManifestReport {
  readonly books: readonly {
    readonly book: string;
    readonly verdicts: readonly ItemVerdict[];
  }[];
  readonly issues: readonly Issue[];
}

// An adventure's people are story data, not content entries, so coverage never sees them; a book's manifest names
// them all the same, as `<adventure>:npc/<id>`, reached by a rule's `from`.
async function adventureNpcs(
  storage: Pick<Storage, "read" | "list">,
  roots: readonly string[],
  editions: ReadonlyMap<string, string>,
): Promise<Entity[]> {
  const out: Entity[] = [];
  for (const root of roots) {
    const files = (await storage.list(`${root}/adventures`))
      .map(({ path }) => path)
      .filter((path) => /\/adventures\/[^/]+\/npcs\.yaml$/.test(path));
    for (const path of files) {
      const folder = path.slice(0, -"/npcs.yaml".length);
      const manifest: unknown = parse(
        (await storage.read(`${folder}/plugin.yaml`)) ?? "",
      );
      const { id: plugin, requires } = (manifest ?? {}) as {
        id?: unknown;
        requires?: { plugin?: unknown }[];
      };
      // The edition of the books it plays from, so a book's heading matches by name.
      const edition =
        (requires ?? [])
          .map((need) => editions.get(String(need.plugin)))
          .find((found) => found !== undefined) ?? "";
      const npcs: unknown = parse((await storage.read(path)) ?? "");
      if (typeof plugin !== "string" || !Array.isArray(npcs)) continue;
      for (const npc of npcs as { id?: unknown; name?: unknown }[]) {
        if (typeof npc.id !== "string" || typeof npc.name !== "string")
          continue;
        out.push({
          id: `${plugin}:npc/${npc.id}`,
          plugin,
          kind: "npc",
          name: npc.name,
          edition,
          library: [],
          about: [],
        });
      }
    }
  }
  return out;
}

// Each book with a manifest under the roots, read against the entities coverage found.
export async function checkManifests(
  storage: Pick<Storage, "read" | "list">,
  roots: readonly string[],
  coverage: CoverageReport,
): Promise<ManifestReport> {
  const editions = new Map(
    coverage.books.map(({ book, edition }) => [book, edition]),
  );
  const index = indexEntities([
    ...coverage.entities,
    ...(await adventureNpcs(storage, roots, editions)),
  ]);
  const issues: Issue[] = [];
  const books: ManifestReport["books"][number][] = [];
  for (const root of roots) {
    const found = (await storage.list(`${root}/coverage`))
      .map(({ path }) => /\/coverage\/([^/]+)\.manifest\.yaml$/.exec(path)?.[1])
      .filter((book) => book !== undefined)
      .sort();
    for (const book of found) {
      const path = `${root}/coverage/${book}.manifest.yaml`;
      const manifest = ManifestFileSchema.safeParse(
        parse((await storage.read(path)) ?? ""),
      );
      if (!manifest.success) {
        issues.push(...zodIssues(book, path, manifest.error));
        continue;
      }
      const rulesPath = `${root}/coverage/${book}.yaml`;
      const file = CoverageFileSchema.safeParse(
        parse((await storage.read(rulesPath)) ?? "{}"),
      );
      if (!file.success) {
        issues.push(...zodIssues(book, rulesPath, file.error));
        continue;
      }
      const read = ManifestRulesSchema.safeParse(file.data.manifest ?? {});
      if (!read.success) {
        issues.push(...zodIssues(book, rulesPath, read.error));
        continue;
      }
      const rules = read.data;
      const ids = new Set(manifest.data.items.map((item) => item.id));
      for (const [item, entities] of Object.entries(rules.links ?? {})) {
        if (!ids.has(item))
          issues.push({
            plugin: book,
            file: rulesPath,
            message: `manifest links ${item}, which no item has`,
          });
        for (const id of entities.filter((entity) => !index.byId.has(entity)))
          issues.push({
            plugin: book,
            file: rulesPath,
            message: `manifest links ${item} to ${id}, which no entity has`,
          });
      }
      books.push({
        book,
        verdicts: classifyItems(
          book,
          editions.get(book) ?? "",
          manifest.data.items,
          rules,
          index,
        ),
      });
    }
  }
  return { books, issues };
}

// An item no rule reads, or one a rule says is an entity the book lacks, fails check-pack.
export const manifestFails = (report: ManifestReport): boolean =>
  report.issues.length > 0 ||
  report.books.some(({ verdicts }) =>
    verdicts.some(
      ({ status }) => status === "missing" || status === "unmapped",
    ),
  );

// One line per book, then each missing or unmapped item.
export function formatManifests(report: ManifestReport): string[] {
  const lines: string[] = [];
  for (const { book, verdicts } of report.books) {
    const count = (status: ItemStatus) =>
      verdicts.filter((verdict) => verdict.status === status).length;
    lines.push(
      `Manifest ${book}: ${String(verdicts.length)} items: ${String(count("linked"))} linked, ${String(count("structural"))} structural, ${String(count("not-played"))} not played, ${String(count("missing"))} missing, ${String(count("unmapped"))} unmapped`,
    );
    for (const { item, status, kind } of verdicts) {
      if (status !== "missing" && status !== "unmapped") continue;
      const where = item.table
        ? `${item.path.join(" > ")} [${item.table}]`
        : item.path.join(" > ");
      lines.push(
        `  ${status === "missing" ? `missing ${kind}` : "unmapped"}: ${item.name} (${item.what} ${item.id}, in ${where})`,
      );
    }
  }
  return lines;
}
