import { existsSync, readFileSync } from "node:fs";
import { PLAYER_ACTOR } from "#sdk";
import { PDFDocument } from "pdf-lib";
import { describe, expect, it } from "vitest";
import { fillForm } from "../engine/shell/fill-sheet.ts";
import { PregenSchema } from "../plugins/systems/dnd5.5e/core/schemas.ts";
import { freshActor } from "../plugins/systems/dnd5.5e/core/state.ts";
import { dndUi } from "../plugins/systems/dnd5.5e/ui/index.ts";
import { OFFICIAL_SHEET } from "../plugins/systems/dnd5.5e/ui/official-sheet.ts";
import { testRun } from "./feat-fixtures.ts";

// The owner's copy of the official sheet, in the private books repo: every field the game writes is in its form.
describe.skipIf(!existsSync(OFFICIAL_SHEET))(
  "the official character sheet",
  () => {
    it("fills every mapped field of a level 9 cleric's form, and saves", async () => {
      const run = await testRun();
      const pregen = PregenSchema.parse(run.content("srd52:pregen/cleric"));
      const [first] = pregen.build.levels;
      if (!first) throw new Error("no levels");
      const spells = [
        "bless",
        "spiritual-weapon",
        "revivify",
        "death-ward",
        "flame-strike",
      ].map((name) => `srd52:spell/${name}`);
      const cleric = freshActor({
        id: PLAYER_ACTOR,
        name: "Aldane",
        side: "party",
        source: {
          kind: "character",
          build: {
            ...pregen.build,
            levels: Array.from({ length: 9 }, (_, index) =>
              index === 0
                ? first
                : {
                    ...first,
                    answers: [{ kind: "spells" as const, values: spells }],
                  },
            ),
          },
        },
        hp: 52,
        inventory: ["srd52:item/mace"],
      });
      const [sheet] = dndUi.sheets(
        { actors: { [PLAYER_ACTOR]: cleric }, combat: null, gold: 140.37 },
        run,
      );
      const form = sheet?.form;
      if (!form) throw new Error("no official sheet");
      const { bytes, missing } = await fillForm(
        readFileSync(OFFICIAL_SHEET),
        form,
      );
      expect(missing).toEqual([]);
      const filled = (await PDFDocument.load(bytes)).getForm();
      expect(filled.getTextField("CharacterName").getText()).toBe("Aldane");
      expect(filled.getTextField("Spells 1074").getText()).toBe("Flame Strike"); // the first level 5 line
      expect(filled.getCheckBox("Check Box 21").isChecked()).toBe(true); // a Wisdom save proficiency
    });
  },
);
