// The character sheet laid out to print (PrintSheet in engine/shell/system-ui.ts, matched by shape): an
// original two-page layout in the familiar order of a 5e sheet, built from the screen sheet's own sections.

interface Row {
  readonly label: string;
  readonly value: string;
  readonly detail?: string;
  readonly note?: string;
  readonly marked?: boolean;
}

interface Section {
  readonly title: string;
  readonly rows: readonly Row[];
  readonly layout?: "list" | "boxes" | "marks";
  readonly mark?: string;
}

export interface SpellLevel {
  readonly level: number; // 0 for cantrips
  readonly slots: string | null; // such as "●●○", or null with no slots of the level
  readonly spells: readonly Row[];
}

// Paper has no buttons, and a long description only where the player keeps it: under a feature.
const plain = ({ label, value, note, marked }: Row, detail?: string): Row => ({
  label,
  value,
  ...(note === undefined ? {} : { note }),
  ...(marked === undefined ? {} : { marked }),
  ...(detail ? { detail } : {}),
});

export function printSheet(
  sections: readonly Section[], // the screen sheet's
  fields: readonly Row[],
  casting: readonly Row[], // the spellcasting ability, save DC and attack, or none
  spellLevels: readonly SpellLevel[],
) {
  const rows = (title: string): readonly Row[] =>
    sections.find((section) => section.title === title)?.rows ?? [];
  const section = (
    title: string,
    from: readonly Row[],
    shape: Omit<Section, "title" | "rows"> = {},
  ): readonly Section[] =>
    from.length > 0
      ? [{ title, rows: from.map((row) => plain(row)), ...shape }]
      : [];
  const marks = (title: string): readonly Section[] =>
    section(title, rows(title), { layout: "marks", mark: "proficient" });
  const spells = spellLevels
    .filter((level) => level.spells.length > 0 || level.slots)
    .flatMap((level) =>
      section(level.level === 0 ? "Cantrips" : `Level ${String(level.level)}`, [
        ...(level.slots ? [{ label: "Slots", value: level.slots }] : []),
        ...level.spells,
      ]),
    );
  const features = [...rows("Features"), ...rows("Granted")];
  return {
    fields: fields.map((row) => plain(row)),
    bands: [
      {
        columns: [
          section("Combat", [...rows("Combat"), ...rows("Senses")], {
            layout: "boxes",
          }),
        ],
      },
      {
        columns: [
          [
            ...section("Abilities", rows("Abilities"), { layout: "boxes" }),
            ...marks("Saving throws"),
          ],
          marks("Skills"),
          [
            ...section("Attacks and actions", rows("Attacks and actions")),
            ...section("Spellcasting", casting),
            ...section("Equipment", rows("Equipment")),
          ],
        ],
      },
      {
        newPage: true,
        columns: [
          spells,
          features.length > 0
            ? [
                {
                  title: "Features and traits",
                  rows: features.map((row) => plain(row, row.detail)),
                },
              ]
            : [],
        ],
      },
    ],
  };
}
