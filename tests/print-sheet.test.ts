import { PLAYER_ACTOR } from "#sdk";
import { describe, expect, it } from "vitest";
import type { PrintSheet, SheetSection } from "../engine/shell/system-ui.ts";
import { PregenSchema } from "../plugins/systems/dnd5.5e/core/schemas.ts";
import { freshActor } from "../plugins/systems/dnd5.5e/core/state.ts";
import { dndUi } from "../plugins/systems/dnd5.5e/ui/index.ts";
import { printSheet } from "../plugins/systems/dnd5.5e/ui/print-sheet.ts";
import { OFFICIAL_SHEET } from "../plugins/systems/dnd5.5e/ui/official-sheet.ts";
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
  it("lays the screen's sections out as a paper 5e sheet, with spells on a page of their own and no buttons", () => {
    const print = printSheet(
      [
        {
          title: "Abilities",
          layout: "boxes",
          rows: [{ label: "STR", value: "+1", note: "13" }],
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
            { label: "Gold", value: "12 gp" },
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
      {
        ac: "16",
        initiative: "+2",
        speed: "30",
        proficiency: "+2",
        inspiration: true,
        hp: "7",
        maxHp: "10",
        tempHp: "",
        hitDice: "1d8",
        hitDiceOf: "1",
        deathSaves: { successes: 1, failures: 2 },
        coins: { gp: 12, sp: 3, cp: 7 },
        passivePerception: "13",
      },
      [{ label: "Save DC", value: "13" }],
      [
        {
          level: 0,
          slots: null,
          max: 0,
          left: 0,
          spells: [{ label: "Light", value: "" }],
        },
        {
          level: 1,
          slots: "●●",
          max: 2,
          left: 2,
          spells: [{ label: "Bless", value: "" }],
        },
        { level: 2, slots: null, max: 0, left: 0, spells: [] },
      ],
    );
    expect(titles(print)).toEqual([
      [
        ["Abilities"],
        ["", "Saving throws", "Skills", ""],
        ["Combat", "", "", "Attacks and spellcasting", "Equipment", "Coins"],
        ["Features and traits"],
      ],
      [["Spellcasting"]],
      [["Cantrips"], ["Level 1"], []],
    ]);
    expect(print.bands[1]?.newPage).toBe(true);
    expect(rowsOf(print, "Abilities")).toEqual([
      { label: "Strength", value: "+1", note: "13" },
    ]);
    const boxes =
      print.bands[0]?.columns.flat().flatMap((section) => section.rows) ?? [];
    expect(boxes).toContainEqual({ label: "Heroic inspiration", value: "●" });
    expect(boxes).toContainEqual({
      label: "Death save failures",
      value: "●●○",
    });
    expect(rowsOf(print, "Coins").map((row) => row.value)).toEqual([
      "7",
      "3",
      "0",
      "12",
      "0",
    ]);
    expect(rowsOf(print, "Level 1")).toEqual([
      { label: "Slots", value: "●●" },
      { label: "Bless", value: "" },
    ]);
    expect(rowsOf(print, "Saving throws")).toEqual([
      { label: "Strength", value: "+3", marked: true },
    ]);
    // Paper keeps a feature's text, and nothing to press or open elsewhere; the gold is in the coin boxes.
    expect(rowsOf(print, "Equipment")).toEqual([
      { label: "Mace", value: "Equipped" },
    ]);
    expect(rowsOf(print, "Attacks and spellcasting")).toEqual([
      { label: "Mace", value: "+3" },
    ]);
    expect(rowsOf(print, "Features and traits")).toEqual([
      { label: "Alert", value: "", detail: "Add your Proficiency Bonus." },
    ]);
  });

  it("prints a level 5 cleric's header, spells by level with slots, and casting numbers, and fills the official sheet's form", async () => {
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
      "Spellcasting class",
      "Ability",
      "Save DC",
      "Attack",
    ]);
    const all = print.bands.flatMap((band) =>
      band.columns.flat().flatMap((section) => section.rows),
    );
    expect(all.some((row) => "option" in row)).toBe(false);
    // The official sheet's form, from the same numbers: its odd field names, boxes and spell lines.
    const { form } = sheet;
    expect(form.path).toBe(OFFICIAL_SHEET);
    expect(form.fields).toMatchObject({
      CharacterName: "Aldane",
      ClassLevel: "Cleric 5",
      "Race ": "Human",
      "SlotsTotal 19": "4",
      "SlotsTotal 21": "2",
      "Spells 1015": "Bless", // the first level 1 line, which the form numbers out of order
      "Check Box 251": true, // and its prepared box
      GP: "12",
    });
    expect(form.fields["SlotsRemaining 19"]).toBeUndefined(); // that box is the slots spent: none
    // A ticked proficiency box beside each proficient save, and an empty one beside the rest.
    expect(form.fields["Check Box 21"]).toBe(true); // Wisdom
    expect(form.fields["Check Box 11"]).toBe(false); // Strength
  });
});
