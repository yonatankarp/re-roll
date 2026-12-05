import { PLAYER_ACTOR } from "#sdk";
import { describe, expect, it } from "vitest";
import type { PrintSheet, SheetSection } from "../engine/shell/system-ui.ts";
import { PregenSchema } from "../plugins/systems/dnd5.5e/core/schemas.ts";
import { freshActor } from "../plugins/systems/dnd5.5e/core/state.ts";
import { dndUi } from "../plugins/systems/dnd5.5e/ui/index.ts";
import { printSheet } from "../plugins/systems/dnd5.5e/ui/print-sheet.ts";
import { testRun } from "./feat-fixtures.ts";

const titles = (print: PrintSheet) =>
  print.bands.map((band) =>
    band.columns.map((column) => column.map((section) => section.title)),
  );

const rowsOf = (print: PrintSheet, title: string) =>
  print.bands
    .flatMap((band) => band.columns.flat())
    .find((section: SheetSection) => section.title === title)?.rows ?? [];

describe("the printed character sheet", () => {
  it("lays the screen's sections out as a two-page 5e sheet, without buttons", () => {
    const print = printSheet(
      [
        {
          title: "Combat",
          layout: "boxes",
          rows: [{ label: "AC", value: "16" }],
        },
        {
          title: "Senses",
          rows: [{ label: "Passive Perception", value: "13" }],
        },
        {
          title: "Abilities",
          layout: "boxes",
          rows: [{ label: "STR", value: "+1" }],
        },
        {
          title: "Saving throws",
          layout: "marks",
          rows: [{ label: "Strength", value: "+3", marked: true }],
        },
        {
          title: "Skills",
          layout: "marks",
          rows: [{ label: "Athletics", value: "+3" }],
        },
        {
          title: "Attacks and actions",
          rows: [{ label: "Mace", value: "+3", detail: "A long story" }],
        },
        {
          title: "Equipment",
          rows: [
            {
              label: "Mace",
              value: "Equipped",
              detail: "Item text",
              option: { id: "stow:mace", label: "Stow" },
            } as never,
          ],
        },
        {
          title: "Features",
          rows: [
            {
              label: "Alert",
              value: "",
              detail: "Add your Proficiency Bonus.",
            },
          ],
        },
        { title: "Granted", rows: [] },
        { title: "Picks", rows: [{ label: "Change a cantrip", value: "" }] },
      ],
      [{ label: "Class and level", value: "Cleric 1" }],
      [{ label: "Save DC", value: "13" }],
      [
        { level: 0, slots: null, spells: [{ label: "Light", value: "" }] },
        { level: 1, slots: "●●", spells: [{ label: "Bless", value: "" }] },
        { level: 2, slots: null, spells: [] },
      ],
    );
    expect(titles(print)).toEqual([
      [["Combat"]],
      [
        ["Abilities", "Saving throws"],
        ["Skills"],
        ["Attacks and actions", "Spellcasting", "Equipment"],
      ],
      [["Cantrips", "Level 1"], ["Features and traits"]],
    ]);
    expect(print.bands[2]?.newPage).toBe(true);
    expect(rowsOf(print, "Combat").map((row) => row.label)).toEqual([
      "AC",
      "Passive Perception",
    ]);
    expect(rowsOf(print, "Level 1")).toEqual([
      { label: "Slots", value: "●●" },
      { label: "Bless", value: "" },
    ]);
    expect(rowsOf(print, "Saving throws")).toEqual([
      { label: "Strength", value: "+3", marked: true },
    ]);
    // Paper keeps a feature's text, and nothing to press or open elsewhere.
    expect(rowsOf(print, "Equipment")).toEqual([
      { label: "Mace", value: "Equipped" },
    ]);
    expect(rowsOf(print, "Attacks and actions")).toEqual([
      { label: "Mace", value: "+3" },
    ]);
    expect(rowsOf(print, "Features and traits")).toEqual([
      { label: "Alert", value: "", detail: "Add your Proficiency Bonus." },
    ]);
  });

  it("prints a level 5 cleric's header, spells by level with slots, and casting numbers", async () => {
    const run = await testRun();
    const pregen = PregenSchema.parse(run.content("srd52:pregen/cleric"));
    const [first] = pregen.build.levels;
    if (!first) throw new Error("no levels");
    const spells = ["bless", "spiritual-weapon", "revivify"].map(
      (name) => `srd52:spell/${name}`,
    );
    const cleric = freshActor({
      id: PLAYER_ACTOR,
      name: "Aldane",
      side: "party",
      source: {
        kind: "character",
        build: {
          ...pregen.build,
          levels: Array.from({ length: 5 }, (_, index) =>
            index === 0
              ? first
              : {
                  ...first,
                  answers: [{ kind: "spells" as const, values: spells }],
                },
          ),
        },
      },
      hp: 30,
      inventory: [],
    });
    const [sheet] = dndUi.sheets(
      { actors: { [PLAYER_ACTOR]: cleric }, combat: null, gold: 12 },
      run,
    );
    const print = sheet?.print;
    if (!print) throw new Error("no printed sheet");
    expect(print.fields).toContainEqual({
      label: "Class and level",
      value: "Cleric 5",
    });
    expect(rowsOf(print, "Level 1")[0]).toEqual({
      label: "Slots",
      value: "●●●●",
    });
    expect(rowsOf(print, "Level 3")).toContainEqual(
      expect.objectContaining({ label: "Revivify" }),
    );
    expect(rowsOf(print, "Spellcasting").map((row) => row.label)).toEqual([
      "Ability",
      "Save DC",
      "Attack",
    ]);
    const all = print.bands.flatMap((band) =>
      band.columns.flat().flatMap((section) => section.rows),
    );
    expect(all.some((row) => "option" in row)).toBe(false);
  });
});
