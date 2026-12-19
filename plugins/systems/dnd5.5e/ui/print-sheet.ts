// The character sheet laid out to print (PrintSheet in engine/shell/system-ui.ts, matched by shape), in the
// arrangement every 5e player knows from paper: abilities down the left beside saves and skills, the combat
// block, attacks, equipment and coins in the middle, features on the right, and the spells on a page of their
// own. The look is the game's own.

export interface Row {
  readonly label: string;
  readonly value: string;
  readonly detail?: string;
  readonly note?: string;
  readonly marked?: boolean;
}

export interface Section {
  readonly title: string; // empty for a group of boxes with no heading
  readonly rows: readonly Row[];
  readonly layout?: "list" | "boxes" | "marks";
  readonly mark?: string;
}

export interface SpellLevel {
  readonly level: number; // 0 for cantrips
  readonly slots: string | null; // such as "●●○", or null with no slots of the level
  readonly max: number; // slots of the level, 0 for cantrips
  readonly left: number;
  readonly spells: readonly Row[];
}

// The numbers a paper sheet keeps in boxes, already written out.
export interface Vitals {
  readonly ac: string;
  readonly initiative: string;
  readonly speed: string;
  readonly proficiency: string;
  readonly inspiration: boolean;
  readonly hp: string;
  readonly maxHp: string;
  readonly tempHp: string;
  readonly hitDice: string; // left, such as "3d8"
  readonly hitDiceOf: string; // all of them
  readonly deathSaves: {
    readonly successes: number;
    readonly failures: number;
  };
  readonly coins: {
    readonly gp: number;
    readonly sp: number;
    readonly cp: number;
  };
  readonly passivePerception: string;
}

const ABILITY_NAMES: Readonly<Record<string, string>> = {
  STR: "Strength",
  DEX: "Dexterity",
  CON: "Constitution",
  INT: "Intelligence",
  WIS: "Wisdom",
  CHA: "Charisma",
};

// Paper has no buttons, and a long description only where the player keeps it: under a feature.
const plain = ({ label, value, note, marked }: Row, detail?: string): Row => ({
  label,
  value,
  ...(note === undefined ? {} : { note }),
  ...(marked === undefined ? {} : { marked }),
  ...(detail ? { detail } : {}),
});

const ticks = (filled: number, of: number) =>
  "●".repeat(filled) + "○".repeat(Math.max(0, of - filled));

const boxes = (title: string, rows: readonly Row[]): Section => ({
  title,
  layout: "boxes",
  rows,
});

// Sections into columns of about the same length, in order.
function balance(
  sections: readonly Section[],
  count: number,
): readonly (readonly Section[])[] {
  const size = (section: Section) => section.rows.length + 2; // a heading counts as two rows
  const total = sections.reduce((sum, section) => sum + size(section), 0);
  const columns: Section[][] = Array.from({ length: count }, () => []);
  let filled = 0;
  for (const section of sections) {
    const at = Math.min(count - 1, Math.floor((filled * count) / total));
    columns[at]?.push(section);
    filled += size(section);
  }
  return columns;
}

export function printSheet(
  sections: readonly Section[], // the screen sheet's
  fields: readonly Row[],
  vitals: Vitals,
  casting: readonly Row[], // the spellcasting class, ability, save DC and attack, or none
  spellLevels: readonly SpellLevel[],
) {
  const rows = (title: string): readonly Row[] =>
    (sections.find((section) => section.title === title)?.rows ?? []).map(
      (row) => plain(row),
    );
  const listed = (title: string, from: readonly Row[]): readonly Section[] =>
    from.length > 0 ? [{ title, rows: from }] : [];
  const marks = (title: string): Section => ({
    title,
    layout: "marks",
    mark: "proficient",
    rows: rows(title),
  });
  const features = [
    ...(sections.find((section) => section.title === "Features")?.rows ?? []),
    ...(sections.find((section) => section.title === "Granted")?.rows ?? []),
  ].map((row) => plain(row, row.detail));
  const spells = spellLevels
    .filter((level) => level.spells.length > 0 || level.slots)
    .map((level) => ({
      title: level.level === 0 ? "Cantrips" : `Level ${String(level.level)}`,
      rows: [
        ...(level.slots ? [{ label: "Slots", value: level.slots }] : []),
        ...level.spells,
      ],
    }));
  const { coins, deathSaves } = vitals;
  return {
    fields: fields.map((row) => plain(row)),
    bands: [
      {
        widths: [1, 2, 2.8, 2.4],
        columns: [
          [
            boxes(
              "Abilities",
              rows("Abilities").map((row) => ({
                ...row,
                label: ABILITY_NAMES[row.label] ?? row.label,
              })),
            ),
          ],
          [
            boxes("", [
              { label: "Proficiency bonus", value: vitals.proficiency },
              {
                label: "Heroic inspiration",
                value: vitals.inspiration ? "●" : "○",
              },
            ]),
            marks("Saving throws"),
            marks("Skills"),
            boxes("", [
              { label: "Passive Perception", value: vitals.passivePerception },
            ]),
          ],
          [
            boxes("Combat", [
              { label: "Armor Class", value: vitals.ac },
              { label: "Initiative", value: vitals.initiative },
              { label: "Speed", value: vitals.speed, note: "feet" },
            ]),
            boxes("", [
              { label: "Current HP", value: vitals.hp },
              { label: "HP maximum", value: vitals.maxHp },
              { label: "Temporary HP", value: vitals.tempHp },
            ]),
            boxes("", [
              {
                label: "Hit dice",
                value: vitals.hitDice,
                note: `of ${vitals.hitDiceOf}`,
              },
              {
                label: "Death save successes",
                value: ticks(deathSaves.successes, 3),
              },
              {
                label: "Death save failures",
                value: ticks(deathSaves.failures, 3),
              },
            ]),
            ...listed("Attacks and spellcasting", rows("Attacks and actions")),
            // The purse is in the coin boxes.
            ...listed(
              "Equipment",
              rows("Equipment").filter((row) => row.label !== "Gold"),
            ),
            boxes("Coins", [
              { label: "CP", value: String(coins.cp) },
              { label: "SP", value: String(coins.sp) },
              { label: "EP", value: "0" },
              { label: "GP", value: String(coins.gp) },
              { label: "PP", value: "0" },
            ]),
          ],
          listed("Features and traits", features),
        ],
      },
      ...(casting.length > 0 || spells.length > 0
        ? [
            {
              newPage: true,
              columns: [[boxes("Spellcasting", casting)]],
            },
            { columns: balance(spells, 3) },
          ]
        : []),
    ],
  };
}
