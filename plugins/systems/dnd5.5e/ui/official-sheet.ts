import type { Row, Section, SpellLevel, Vitals } from "./print-sheet.ts";

// The official 5e form-fillable character sheet, filled from the same numbers as the printed sheet (FormSheet
// in engine/shell/system-ui.ts, matched by shape). The PDF is the owner's own copy in the private books repo;
// only its field names are here, read from the form, quirks such as trailing spaces included.

export const OFFICIAL_SHEET =
  "books/assets/sheets/dnd_5e_charactersheet_formfillable.pdf";

// The form's fields by what they hold: [score, modifier] for each ability, then saves and skills with each
// one's proficiency box, in the sheet's order.
const ABILITY_FIELDS: Readonly<Record<string, readonly [string, string]>> = {
  STR: ["STR", "STRmod"],
  DEX: ["DEX", "DEXmod "],
  CON: ["CON", "CONmod"],
  INT: ["INT", "INTmod"],
  WIS: ["WIS", "WISmod"],
  CHA: ["CHA", "CHamod"],
};

const SAVE_FIELDS: Readonly<Record<string, readonly [string, string]>> = {
  Strength: ["ST Strength", "Check Box 11"],
  Dexterity: ["ST Dexterity", "Check Box 18"],
  Constitution: ["ST Constitution", "Check Box 19"],
  Intelligence: ["ST Intelligence", "Check Box 20"],
  Wisdom: ["ST Wisdom", "Check Box 21"],
  Charisma: ["ST Charisma", "Check Box 22"],
};

const SKILL_FIELDS: Readonly<Record<string, readonly [string, string]>> = {
  Acrobatics: ["Acrobatics", "Check Box 23"],
  "Animal Handling": ["Animal", "Check Box 24"],
  Arcana: ["Arcana", "Check Box 25"],
  Athletics: ["Athletics", "Check Box 26"],
  Deception: ["Deception ", "Check Box 27"],
  History: ["History ", "Check Box 28"],
  Insight: ["Insight", "Check Box 29"],
  Intimidation: ["Intimidation", "Check Box 30"],
  Investigation: ["Investigation ", "Check Box 31"],
  Medicine: ["Medicine", "Check Box 32"],
  Nature: ["Nature", "Check Box 33"],
  Perception: ["Perception ", "Check Box 34"],
  Performance: ["Performance", "Check Box 35"],
  Persuasion: ["Persuasion", "Check Box 36"],
  Religion: ["Religion", "Check Box 37"],
  "Sleight of Hand": ["SleightofHand", "Check Box 38"],
  Stealth: ["Stealth ", "Check Box 39"],
  Survival: ["Survival", "Check Box 40"],
};

const WEAPON_FIELDS = [
  ["Wpn Name", "Wpn1 AtkBonus", "Wpn1 Damage"],
  ["Wpn Name 2", "Wpn2 AtkBonus ", "Wpn2 Damage "],
  ["Wpn Name 3", "Wpn3 AtkBonus  ", "Wpn3 Damage "],
] as const;

// Each spell level's lines top to bottom ("Spells " and the number), and the prepared box beside each
// ("Check Box " and the number), as they sit on the page: the form numbers them out of order.
const SPELL_LINES = [
  ["1014", "1016", "1017", "1018", "1019", "1020", "1021", "1022"],
  [
    "1015",
    "1023",
    "1024",
    "1025",
    "1026",
    "1027",
    "1028",
    "1029",
    "1030",
    "1031",
    "1032",
    "1033",
  ],
  [
    "1046",
    "1034",
    "1035",
    "1036",
    "1037",
    "1038",
    "1039",
    "1040",
    "1041",
    "1042",
    "1043",
    "1044",
    "1045",
  ],
  [
    "1048",
    "1047",
    "1049",
    "1050",
    "1051",
    "1052",
    "1053",
    "1054",
    "1055",
    "1056",
    "1057",
    "1058",
    "1059",
  ],
  [
    "1061",
    "1060",
    "1062",
    "1063",
    "1064",
    "1065",
    "1066",
    "1067",
    "1068",
    "1069",
    "1070",
    "1071",
    "1072",
  ],
  ["1074", "1073", "1075", "1076", "1077", "1078", "1079", "1080", "1081"],
  ["1083", "1082", "1084", "1085", "1086", "1087", "1088", "1089", "1090"],
  ["1092", "1091", "1093", "1094", "1095", "1096", "1097", "1098", "1099"],
  ["10101", "10100", "10102", "10103", "10104", "10105", "10106"],
  ["10108", "10107", "10109", "101010", "101011", "101012", "101013"],
];
const PREPARED_BOXES = [
  [],
  [
    "251",
    "309",
    "3010",
    "3011",
    "3012",
    "3013",
    "3014",
    "3015",
    "3016",
    "3017",
    "3018",
    "3019",
  ],
  [
    "313",
    "310",
    "3020",
    "3021",
    "3022",
    "3023",
    "3024",
    "3025",
    "3026",
    "3027",
    "3028",
    "3029",
    "3030",
  ],
  [
    "315",
    "314",
    "3031",
    "3032",
    "3033",
    "3034",
    "3035",
    "3036",
    "3037",
    "3038",
    "3039",
    "3040",
    "3041",
  ],
  [
    "317",
    "316",
    "3042",
    "3043",
    "3044",
    "3045",
    "3046",
    "3047",
    "3048",
    "3049",
    "3050",
    "3051",
    "3052",
  ],
  ["319", "318", "3053", "3054", "3055", "3056", "3057", "3058", "3059"],
  ["321", "320", "3060", "3061", "3062", "3063", "3064", "3065", "3066"],
  ["323", "322", "3067", "3068", "3069", "3070", "3071", "3072", "3073"],
  ["325", "324", "3074", "3075", "3076", "3077", "3078"],
  ["327", "326", "3079", "3080", "3081", "3082", "3083"],
];

// An attack's summary, such as "+5, 1d6+1 bludgeoning", split into the form's bonus and damage columns.
function attackColumns(value: string): readonly [string, string] {
  const comma = value.indexOf(", ");
  return /^[+-]\d/.test(value) && comma > 0
    ? [value.slice(0, comma), value.slice(comma + 2)]
    : ["", value];
}

export function officialSheet(
  name: string,
  sections: readonly Section[], // the screen sheet's
  header: readonly Row[],
  vitals: Vitals,
  casting: readonly Row[], // the spellcasting class, ability, save DC and attack, or none
  spellLevels: readonly SpellLevel[],
) {
  const rows = (title: string): readonly Row[] =>
    sections.find((section) => section.title === title)?.rows ?? [];
  const value = (from: readonly Row[], label: string) =>
    from.find((row) => row.label === label)?.value ?? "";
  const fields: Record<string, string | boolean> = {
    CharacterName: name,
    "CharacterName 2": name,
    ClassLevel: [value(header, "Class and level"), value(header, "Subclass")]
      .filter(Boolean)
      .join(", "),
    Background: value(header, "Background"),
    "Race ": value(header, "Species"),
    XP: value(header, "Experience"),
    Inspiration: vitals.inspiration ? "Yes" : "",
    ProfBonus: vitals.proficiency,
    AC: vitals.ac,
    Initiative: vitals.initiative,
    Speed: vitals.speed,
    HPMax: vitals.maxHp,
    HPCurrent: vitals.hp,
    HPTemp: vitals.tempHp,
    HDTotal: vitals.hitDiceOf,
    HD: vitals.hitDice,
    Passive: vitals.passivePerception,
    CP: String(vitals.coins.cp),
    SP: String(vitals.coins.sp),
    GP: String(vitals.coins.gp),
  };
  ["Check Box 12", "Check Box 13", "Check Box 14"].forEach((box, index) => {
    fields[box] = index < vitals.deathSaves.successes;
  });
  ["Check Box 15", "Check Box 16", "Check Box 17"].forEach((box, index) => {
    fields[box] = index < vitals.deathSaves.failures;
  });
  for (const row of rows("Abilities")) {
    const [score, mod] = ABILITY_FIELDS[row.label] ?? [];
    if (score && mod) {
      fields[score] = row.note ?? "";
      fields[mod] = row.value;
    }
  }
  for (const [title, table] of [
    ["Saving throws", SAVE_FIELDS],
    ["Skills", SKILL_FIELDS],
  ] as const) {
    for (const row of rows(title)) {
      const [field, box] = table[row.label] ?? [];
      if (field && box) {
        fields[field] = row.value;
        fields[box] = row.marked ?? false;
      }
    }
  }
  // Weapons first, then attack cantrips, as a paper sheet lists them; what the three rows can't hold goes below.
  const attacks = [
    ...rows("Attacks and actions"),
    ...(spellLevels.find((level) => level.level === 0)?.spells ?? []),
  ].filter((row) => row.value);
  WEAPON_FIELDS.forEach(([nameField, bonusField, damageField], index) => {
    const row = attacks[index];
    if (!row) return;
    const [bonus, damage] = attackColumns(row.value);
    fields[nameField] = row.label;
    fields[bonusField] = bonus;
    fields[damageField] = damage;
  });
  fields.AttacksSpellcasting = attacks
    .slice(WEAPON_FIELDS.length)
    .map((row) => `${row.label}: ${row.value}`)
    .join("\n");
  fields.Equipment = rows("Equipment")
    .filter((row) => row.label !== "Gold") // the purse is in the coin boxes
    .map((row) => (row.value ? `${row.label} (${row.value})` : row.label))
    .join("\n");
  // The names on the front, and each one's text on the back, where there's room.
  const features = [...rows("Features"), ...rows("Granted")];
  fields["Features and Traits"] = features.map((row) => row.label).join("\n");
  fields["Feat+Traits"] = features
    .map((row) => (row.detail ? `${row.label}. ${row.detail}` : row.label))
    .join("\n");
  if (casting.length > 0) {
    fields["Spellcasting Class 2"] = value(casting, "Spellcasting class");
    fields["SpellcastingAbility 2"] = value(casting, "Ability");
    fields["SpellSaveDC  2"] = value(casting, "Save DC");
    fields["SpellAtkBonus 2"] = value(casting, "Attack");
  }
  for (const level of spellLevels) {
    const lines = SPELL_LINES[level.level] ?? [];
    const boxes = PREPARED_BOXES[level.level] ?? [];
    if (level.level > 0 && level.max > 0) {
      fields[`SlotsTotal ${String(level.level + 18)}`] = String(level.max);
      // The form's second box is the slots spent.
      fields[`SlotsRemaining ${String(level.level + 18)}`] =
        level.left < level.max ? String(level.max - level.left) : "";
    }
    level.spells.slice(0, lines.length).forEach((spell, index) => {
      fields[`Spells ${lines[index] ?? ""}`] = spell.label;
      const box = boxes[index];
      if (box) fields[`Check Box ${box}`] = true; // every spell the sheet lists is ready to cast
    });
  }
  return {
    path: OFFICIAL_SHEET,
    textSize: 8,
    // Empty fields stay as the form left them.
    fields: Object.fromEntries(
      Object.entries(fields).filter(([, filled]) => filled !== ""),
    ),
  };
}
