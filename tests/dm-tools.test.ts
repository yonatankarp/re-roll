import { describe, expect, it } from "vitest";
import { dnd55e } from "../plugins/systems/dnd5.5e/core/index.ts";

// Made-up entries, names and ids only.
const puzzle = {
  id: "almanac:puzzle/three-bells",
  name: "Three Bells",
  difficulty: "easy",
  text: "Three bells hang over a locked door.",
  solution: "Ring them from smallest to largest.",
  hints: [
    {
      ability: "int",
      skills: ["investigation"],
      dc: 10,
      text: "The bells differ in size.",
    },
    {
      ability: "cha",
      skills: ["intimidation", "persuasion"],
      dc: 15,
      text: "The warden hums a rising tune.",
    },
  ],
};
const sidekick = {
  id: "almanac:sidekick-class/lookout",
  name: "Lookout",
  text: "A sidekick who watches the road.",
  levels: [
    {
      level: 1,
      proficiencyBonus: 2,
      features: ["almanac:feature/lookout-keen-eyes"],
    },
    { level: 2, proficiencyBonus: 2, values: { "Watch Dice": "1" } },
  ],
};

describe("the DM's puzzles and sidekick classes", () => {
  const kinds = dnd55e.contentKinds;

  it("register as lore kinds named for their ids, so coverage links them only where a rule asks", () => {
    expect([kinds.puzzles?.idPrefix, kinds.puzzles?.lore]).toEqual([
      "puzzle",
      true,
    ]);
    expect([
      kinds["sidekick-classes"]?.idPrefix,
      kinds["sidekick-classes"]?.lore,
    ]).toEqual(["sidekick-class", true]);
  });

  it("read a puzzle with its hint checks, and default the lists it leaves out", () => {
    const read = kinds.puzzles?.parse(puzzle);
    expect(read?.ok).toBe(true);
    const bare = kinds.puzzles?.parse({
      ...puzzle,
      hints: undefined,
      difficulty: undefined,
    });
    expect(bare?.ok && bare.entry).toMatchObject({ hints: [] });
  });

  it("refuse a puzzle with no solution, a hint with an unknown skill, or a field it doesn't know", () => {
    for (const bad of [
      { ...puzzle, solution: undefined },
      {
        ...puzzle,
        hints: [{ ability: "int", skills: ["guesswork"], dc: 10, text: "x" }],
      },
      { ...puzzle, reward: "a key" },
    ])
      expect(kinds.puzzles?.parse(bad).ok).toBe(false);
  });

  it("read a sidekick class's level table and reference each level's features", () => {
    const read = kinds["sidekick-classes"]?.parse(sidekick);
    expect(read?.ok && read.references).toEqual([
      "almanac:feature/lookout-keen-eyes",
    ]);
    expect(read?.ok && read.entry).toMatchObject({
      levels: [{ values: {} }, { features: [], values: { "Watch Dice": "1" } }],
    });
  });

  it("refuse a sidekick class with no levels or a level past 20", () => {
    for (const bad of [
      { ...sidekick, levels: [] },
      { ...sidekick, levels: [{ level: 21, proficiencyBonus: 6 }] },
    ])
      expect(kinds["sidekick-classes"]?.parse(bad).ok).toBe(false);
  });
});
