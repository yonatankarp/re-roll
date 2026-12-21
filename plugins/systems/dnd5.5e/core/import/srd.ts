// The SRD 5.2 prints its entries from the 2024 core books, so a section linked to the SRD's copy describes the core
// book's entry too: the family a Monster Manual stat block is in, the PHB entry a ruling rules on.
export const SRD = "srd52";
export const CORE_BOOKS = ["phb", "monster-manual", "dmg"] as const;

// The core books' entries an SRD entry copies: those of its kind whose id ends with its own id's tail, behind
// the names the core book's ids carry and the SRD's leave out (a class's feature and subclass, "barbarian-rage").
// `owners` gives those names for an SRD id, one for each class or subclass that grants it.
export function srdOriginals(
  ids: Iterable<string>,
  owners: ReadonlyMap<string, readonly string[]> = new Map(),
): (id: string) => readonly string[] {
  const known = new Set(ids);
  return (id) => {
    if (!id.startsWith(`${SRD}:`)) return [];
    const rest = id.slice(SRD.length + 1);
    const slash = rest.indexOf("/");
    const tails = [
      rest,
      ...(owners.get(id) ?? []).map(
        (owner) =>
          `${rest.slice(0, slash + 1)}${owner}-${rest.slice(slash + 1)}`,
      ),
    ];
    return CORE_BOOKS.flatMap((book) =>
      tails.map((tail) => `${book}:${tail}`),
    ).filter((original) => known.has(original));
  };
}

interface Granting {
  readonly id: string;
  readonly class?: string;
  readonly levels?: readonly { readonly grants?: readonly string[] }[];
}

const tailOf = (id: string) => id.slice(id.indexOf("/") + 1);

// Each SRD subclass's and feature's owner names, from the SRD's classes and subclasses: a class's feature and
// subclass carry the class's name, a subclass's feature the class's and the subclass's. The SRD prints a feature
// more than one class grants once (Evasion, Extra Attack), so it copies each class's.
export function srdOwners(
  classes: readonly Granting[],
  subclasses: readonly Granting[],
): Map<string, readonly string[]> {
  const found = new Map<string, Set<string>>();
  const add = (id: string, owner: string) =>
    found.set(id, (found.get(id) ?? new Set()).add(owner));
  const granted = (entry: Granting) =>
    (entry.levels ?? []).flatMap((level) => level.grants ?? []);
  for (const entry of classes)
    for (const id of granted(entry)) add(id, tailOf(entry.id));
  for (const entry of subclasses) {
    if (entry.class === undefined) continue;
    const owner = tailOf(entry.class);
    add(entry.id, owner);
    for (const id of granted(entry)) add(id, `${owner}-${tailOf(entry.id)}`);
  }
  return new Map([...found].map(([id, names]) => [id, [...names]]));
}
