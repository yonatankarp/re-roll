import { isMap, isSeq, parseDocument } from "yaml";

// Three-way merge of a re-imported entry. The base is the draft the approved entry came from, the draft is the
// new one, and the current entry is what the book holds now, hand edits included. What the draft changed since the
// base comes in, what a person changed stays, and where both changed the same value the person's value stays and
// the path is reported as a conflict.
export interface EntryMerge {
  readonly value: unknown;
  readonly conflicts: readonly string[];
}

export function mergeEntry(
  base: unknown,
  draft: unknown,
  current: unknown,
): EntryMerge {
  const conflicts: string[] = [];
  const value = merge(base, draft, current, "", conflicts);
  return { value, conflicts };
}

// Rewrites an approved entry's file to hold the merged entry, touching only the values that changed so the
// comments on everything else survive. Null when nothing changed.
export function rewriteEntry(text: string, merged: unknown): string | null {
  const doc = parseDocument(text);
  const current: unknown = (doc.toJS() as unknown[])[0];
  if (same(current, merged)) return null;
  apply(doc, [0], current, merged);
  return doc.toString();
}

type Doc = ReturnType<typeof parseDocument>;

function apply(
  doc: Doc,
  path: readonly (string | number)[],
  from: unknown,
  to: unknown,
): void {
  if (same(from, to)) return;
  const node: unknown = doc.getIn(path, true);
  if (isMap(node) && isRecord(from) && isRecord(to)) {
    for (const key of Object.keys(from)) {
      if (!Object.hasOwn(to, key)) doc.deleteIn([...path, key]);
    }
    for (const [key, value] of Object.entries(to)) {
      apply(doc, [...path, key], from[key], value);
    }
    return;
  }
  if (
    isSeq(node) &&
    Array.isArray(from) &&
    Array.isArray(to) &&
    from.length === to.length
  ) {
    to.forEach((value: unknown, index) => {
      apply(doc, [...path, index], from[index], value);
    });
    return;
  }
  doc.setIn(path, doc.createNode(to));
}

function merge(
  base: unknown,
  draft: unknown,
  current: unknown,
  path: string,
  conflicts: string[],
): unknown {
  if (same(base, draft)) return current;
  if (same(base, current)) return draft;
  if (same(draft, current)) return current;
  if (
    isRecord(draft) &&
    isRecord(current) &&
    (isRecord(base) || base === undefined)
  ) {
    const from = isRecord(base) ? base : {};
    const out: Record<string, unknown> = {};
    for (const key of new Set([
      ...Object.keys(current),
      ...Object.keys(draft),
    ])) {
      const value = merge(
        from[key],
        draft[key],
        current[key],
        `${path}.${key}`,
        conflicts,
      );
      if (value !== undefined) out[key] = value;
    }
    return out;
  }
  if (Array.isArray(base) && Array.isArray(draft) && Array.isArray(current)) {
    return mergeList(base, draft, current, path, conflicts);
  }
  conflicts.push(path || ".");
  return current;
}

function mergeList(
  base: readonly unknown[],
  draft: readonly unknown[],
  current: readonly unknown[],
  path: string,
  conflicts: string[],
): unknown[] {
  const all = [...base, ...draft, ...current];
  // Actions, traits and the like are matched by name, the nth of a name with the nth.
  if (all.every((item) => isRecord(item) && typeof item.name === "string")) {
    const nameOf = (item: unknown) => (item as { name: string }).name;
    const nth = (list: readonly unknown[], name: string, n: number) =>
      list.filter((item) => nameOf(item) === name)[n];
    const seen = new Map<string, number>();
    const out: unknown[] = [];
    for (const item of current) {
      const name = nameOf(item);
      const n = seen.get(name) ?? 0;
      seen.set(name, n + 1);
      const was = nth(base, name, n);
      const now = nth(draft, name, n);
      if (was !== undefined && now === undefined) {
        if (same(was, item)) continue; // the draft dropped it, and nobody had touched it
        conflicts.push(`${path}[${name}]`);
        out.push(item);
        continue;
      }
      out.push(
        was === undefined && now === undefined
          ? item
          : merge(was, now, item, `${path}[${name}]`, conflicts),
      );
    }
    // What the draft added goes after its predecessor in the draft, or at the end.
    const counts = new Map<string, number>();
    draft.forEach((item, index) => {
      const name = nameOf(item);
      const n = counts.get(name) ?? 0;
      counts.set(name, n + 1);
      if (
        nth(base, name, n) !== undefined ||
        nth(current, name, n) !== undefined
      )
        return;
      const before = draft[index - 1];
      const at =
        before === undefined
          ? -1
          : out.findIndex((other) => nameOf(other) === nameOf(before));
      out.splice(at < 0 ? out.length : at + 1, 0, item);
    });
    return out;
  }
  if (base.length === draft.length && draft.length === current.length) {
    return current.map((item, index) =>
      merge(
        base[index],
        draft[index],
        item,
        `${path}[${String(index)}]`,
        conflicts,
      ),
    );
  }
  // Otherwise a set, as passives: what the draft took away goes, what it added comes, the rest stays.
  const dropped = base.filter(
    (item) => !draft.some((other) => same(item, other)),
  );
  const out = current.filter(
    (item) => !dropped.some((other) => same(item, other)),
  );
  for (const item of draft) {
    if (base.some((other) => same(item, other))) continue;
    if (!out.some((other) => same(item, other))) out.push(item);
  }
  return out;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

export function same(a: unknown, b: unknown): boolean {
  if (a === b) return true;
  if (Array.isArray(a)) {
    return (
      Array.isArray(b) &&
      a.length === b.length &&
      a.every((item, index) => same(item, b[index]))
    );
  }
  if (isRecord(a) && isRecord(b)) {
    const keys = Object.keys(a);
    return (
      keys.length === Object.keys(b).length &&
      keys.every((key) => Object.hasOwn(b, key) && same(a[key], b[key]))
    );
  }
  return false;
}
