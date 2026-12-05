// Throwaway proof of concept (slm-poc.html): one hand-written scene and a no-model keyword baseline.
// Nothing here reaches the game. Skill ids mirror SKILL_ABILITIES in the dnd5.5e plugin.

export type SkillId =
  | "acrobatics"
  | "animalHandling"
  | "arcana"
  | "athletics"
  | "deception"
  | "history"
  | "insight"
  | "intimidation"
  | "investigation"
  | "medicine"
  | "nature"
  | "perception"
  | "performance"
  | "persuasion"
  | "religion"
  | "sleightOfHand"
  | "stealth"
  | "survival";

export interface Skill {
  readonly id: SkillId;
  readonly name: string;
  readonly bonus: number;
  // Phrased the way a player types an action, since the embedding model compares sentences.
  readonly embed: string;
}

export interface Choice {
  readonly id: string;
  readonly label: string;
  readonly skill?: SkillId;
  readonly dc?: number;
}

export interface Target {
  readonly id: string;
  readonly name: string;
  readonly embed: string;
  readonly words: readonly string[]; // for the keyword baseline
}

export const SCENE = {
  title: "The Toll Gate at Harrowford",
  text: "Rain hammers the gatehouse. A loaded cart blocks the road, its horse rearing in the traces, while a guard with a lantern squints at you from under the arch.",
  hero: "Wren Ashdown, half-elf rogue, level 3",
  choices: [
    {
      id: "calm-horse",
      label: "Calm the panicked horse",
      skill: "animalHandling",
      dc: 12,
    },
    {
      id: "talk-past",
      label: "Talk your way past the guard",
      skill: "persuasion",
      dc: 14,
    },
    {
      id: "climb-wall",
      label: "Climb the wall beside the gate",
      skill: "athletics",
      dc: 13,
    },
    { id: "wait", label: "Wait for the rain to stop" },
  ] satisfies readonly Choice[] as readonly Choice[],
  targets: [
    {
      id: "brenna",
      name: "Brenna, the gate guard",
      embed:
        "Brenna, the gate guard: a tired soldier with a lantern and a spear who checks travellers at the gate",
      words: ["brenna", "guard", "soldier", "sentry", "watchman"],
    },
    {
      id: "thistle",
      name: "Thistle, the cart horse",
      embed:
        "Thistle, the cart horse: a frightened animal rearing and kicking in its harness",
      words: ["thistle", "horse", "mare", "animal", "beast", "pony"],
    },
    {
      id: "marl",
      name: "Old Marl, the carter",
      embed:
        "Old Marl, the carter: a nervous old merchant who owns the cart and the horse",
      words: ["marl", "carter", "merchant", "driver", "old man", "trader"],
    },
    {
      id: "place",
      name: "the place",
      embed:
        "the place itself: the town wall, the gate, the road, the loaded cart and the rain",
      words: [],
    },
  ] satisfies readonly Target[] as readonly Target[],
  // Free actions with no roll still spend time.
  clock: { name: "The gate shuts at dusk", size: 6 },
  // People who would see what the hero does; 2024 attitudes run hostile, indifferent, friendly.
  witnesses: { brenna: 1, marl: 2 } as Readonly<Record<string, number>>,
  // The scene's own improvise hooks; one that fits beats the general outcomes.
  hooks: [
    {
      id: "feed-horse",
      target: "thistle",
      embed: "I feed the horse an apple, a carrot or a handful of oats",
      line: "Thistle crunches it and leans into your hand, calmer already.",
      effect: "advantage on your next Animal Handling check",
    },
  ] satisfies readonly Hook[] as readonly Hook[],
} as const;

export interface Hook {
  readonly id: string;
  readonly target: string; // the hook only fires when the action is aimed here
  readonly embed: string;
  readonly line: string;
  readonly effect: string;
}

export const ATTITUDES = ["hostile", "indifferent", "friendly"] as const;

// The scene after the gate, which only reads what the free actions changed (options 1 and 2).
export const NEXT = {
  inside: {
    title: "Harrowford Market at Dusk",
    text: "Lamps are being lit along the stalls. Marl unloads his cart, and Brenna, off duty now, walks the square.",
    present: ["brenna", "marl"],
  },
  outside: {
    title: "Outside the Walls",
    text: "The gate is barred for the night. Rain runs off the wall, and the road behind you is dark.",
    present: [],
  },
} as const;

// Stock reactions by attitude: what a narrator model (option 3) would write instead.
export const GREETINGS: Readonly<Record<(typeof ATTITUDES)[number], string>> = {
  hostile: "{name} sees you and scowls.",
  indifferent: "{name} glances at you and looks away.",
  friendly: "{name} waves you over with a smile.",
};

export const SKILLS: readonly Skill[] = [
  {
    id: "acrobatics",
    name: "Acrobatics",
    bonus: 5,
    embed:
      "I flip, tumble, balance on a ledge, dodge, roll away or keep my footing",
  },
  {
    id: "animalHandling",
    name: "Animal Handling",
    bonus: 1,
    embed:
      "I calm, soothe, tame, ride or steady an animal such as a horse or a dog",
  },
  {
    id: "arcana",
    name: "Arcana",
    bonus: 2,
    embed:
      "I recall what I know about magic, spells, runes, arcane symbols and magical items",
  },
  {
    id: "athletics",
    name: "Athletics",
    bonus: 1,
    embed:
      "I climb a wall, jump a gap, swim, shove, grapple, lift or force something open",
  },
  {
    id: "deception",
    name: "Deception",
    bonus: 5,
    embed:
      "I lie, bluff, trick, con or mislead someone into believing something false",
  },
  {
    id: "history",
    name: "History",
    bonus: 2,
    embed:
      "I recall the history of a place, old wars, kingdoms, legends and noble families",
  },
  {
    id: "insight",
    name: "Insight",
    bonus: 3,
    embed:
      "I read someone's face to tell if they are lying, nervous or hiding their intentions",
  },
  {
    id: "intimidation",
    name: "Intimidation",
    bonus: 3,
    embed: "I threaten, scare, bully or menace someone into doing what I want",
  },
  {
    id: "investigation",
    name: "Investigation",
    bonus: 4,
    embed:
      "I examine clues, inspect a mechanism, study tracks or work out how something happened",
  },
  {
    id: "medicine",
    name: "Medicine",
    bonus: 1,
    embed:
      "I tend wounds, stabilise the dying, treat an illness or work out what killed someone",
  },
  {
    id: "nature",
    name: "Nature",
    bonus: 2,
    embed:
      "I recall what I know about plants, beasts, weather, terrain and the natural world",
  },
  {
    id: "perception",
    name: "Perception",
    bonus: 5,
    embed:
      "I look around, listen, search for something hidden, spot danger or keep watch",
  },
  {
    id: "performance",
    name: "Performance",
    bonus: 3,
    embed:
      "I sing, dance, play music, tell a story or put on a show for a crowd",
  },
  {
    id: "persuasion",
    name: "Persuasion",
    bonus: 5,
    embed:
      "I convince, persuade, charm, negotiate with or reason honestly with someone",
  },
  {
    id: "religion",
    name: "Religion",
    bonus: 0,
    embed:
      "I recall what I know about gods, prayers, holy symbols, rites and the undead",
  },
  {
    id: "sleightOfHand",
    name: "Sleight of Hand",
    bonus: 7,
    embed:
      "I pick a pocket, palm an object, plant something on someone or pick a lock",
  },
  {
    id: "stealth",
    name: "Stealth",
    bonus: 7,
    embed: "I sneak, hide, creep quietly or slip past unseen in the shadows",
  },
  {
    id: "survival",
    name: "Survival",
    bonus: 3,
    embed:
      "I track a creature, find my way, forage for food or survive in the wild",
  },
];

// Actions that need no roll at all. The best of these competes with the skills, so an ordinary or
// silly action is narrated rather than forced into the nearest skill.
export interface NoRoll {
  readonly id: "ordinary" | "rude" | "chat";
  readonly embed: string;
  readonly line: string; // the stock line the journal shows after the player's own words
}

export const NO_ROLL: readonly NoRoll[] = [
  {
    id: "ordinary",
    embed:
      "I do something ordinary that needs no skill: sit down, eat, drink, sleep, yawn, wait, walk over or wave",
    line: "You do so. Nothing much comes of it.",
  },
  {
    id: "ordinary",
    embed:
      "I rest, sit on something, lean against it, stand around, take off my boots or put down my pack",
    line: "You do so. Nothing much comes of it.",
  },
  {
    id: "rude",
    embed:
      "I relieve myself, spit at someone, belch, make a rude gesture, insult someone or do something gross",
    line: "You do so. It doesn't go unnoticed.",
  },
  {
    id: "chat",
    embed: "I say hello, shrug, laugh, nod or chat about the weather",
    line: "Nobody has much to say back.",
  },
];

// The no-model baseline: the first word stem that matches wins.
const KEYWORDS: readonly (readonly [RegExp, SkillId])[] = [
  [/\b(calm|sooth|tame|pet|ride|steady|gentl)/, "animalHandling"],
  [
    /\b(climb|jump|leap|swim|shove|push|grapple|lift|force|break|kick)/,
    "athletics",
  ],
  [/\b(flip|tumbl|balanc|dodge|roll|acrobat)/, "acrobatics"],
  [/\b(sneak|hide|creep|slip|stealth|quiet)/, "stealth"],
  [/\b(lie|lying|bluff|trick|con\b|decei|pretend|fake|disguis)/, "deception"],
  [/\b(threat|intimid|scare|menac|bully|glare)/, "intimidation"],
  [/\b(persuad|convinc|charm|negotiat|reason|plead|ask|talk)/, "persuasion"],
  [/\b(pickpocket|pocket|palm|steal|lock|pick)/, "sleightOfHand"],
  [/\b(search|look|listen|spot|watch|scan|peer)/, "perception"],
  [/\b(examin|inspect|investigat|study|clue|deduc)/, "investigation"],
  [/\b(lying|sincere|motive|read (him|her|them)|sense)/, "insight"],
  [/\b(heal|bandag|wound|treat|medic)/, "medicine"],
  [/\b(track|forag|navigat|hunt|wild)/, "survival"],
  [/\b(sing|danc|play|perform|juggl|story)/, "performance"],
  [/\b(magic|spell|rune|arcane)/, "arcana"],
  [/\b(god|pray|holy|divine|undead)/, "religion"],
  [/\b(plant|herb|weather|beast|nature)/, "nature"],
  [/\b(histor|legend|ancient|recall)/, "history"],
];

const STOP = new Set(
  "i a an the to of and or my your you we our for at in on with by from that this it is try do".split(
    " ",
  ),
);
const words = (text: string): Set<string> =>
  new Set(
    text
      .toLowerCase()
      .split(/[^a-z']+/)
      .filter((word) => word.length > 2 && !STOP.has(word)),
  );

export interface KeywordGuess {
  readonly skill: SkillId | null;
  readonly target: string;
  readonly choice: string | null;
  readonly overlap: number;
}

export function keywordGuess(text: string): KeywordGuess {
  const lower = text.toLowerCase();
  const skill = KEYWORDS.find(([pattern]) => pattern.test(lower))?.[1] ?? null;
  const target =
    SCENE.targets.find((target) =>
      target.words.some((word) => new RegExp(`\\b${word}`).test(lower)),
    )?.id ?? "place";
  // A choice matches when it shares a content word with the action, or its skill is the guessed one.
  const said = words(text);
  let best: { id: string | null; overlap: number } = { id: null, overlap: 0 };
  for (const choice of SCENE.choices) {
    const label = words(choice.label);
    let overlap = [...label].filter((word) => said.has(word)).length;
    if (skill !== null && choice.skill === skill) overlap += 1;
    if (overlap > best.overlap) best = { id: choice.id, overlap };
  }
  return { skill, target, choice: best.id, overlap: best.overlap };
}

// What a consequence model may name: the adventure's own people, groups, places, clocks and clues.
// Anything else it proposes is refused, so it can't invent a cast, a place or a plot.
export const ADVENTURE = {
  people: [
    { id: "brenna", group: "watch" },
    { id: "marl", group: "traders" },
    { id: "thistle", group: null },
  ],
  groups: [
    { id: "watch", name: "Harrowford's town watch" },
    { id: "traders", name: "the carters and merchants of the north road" },
  ],
  places: [
    { id: "gate", name: "the toll gate" },
    { id: "market", name: "Harrowford market" },
    { id: "north-road", name: "the north road" },
  ],
  clocks: [
    { id: "gate", name: "The gate shuts at dusk", size: 6 },
    {
      id: "word",
      name: "Word of the hero spreads through Harrowford",
      size: 4,
    },
  ],
  clues: [
    {
      id: "false-bottom",
      text: "Marl's cart has a false bottom with something hidden in it",
    },
    {
      id: "missing-caravan",
      text: "A caravan vanished on the north road last week",
    },
  ],
} as const;
