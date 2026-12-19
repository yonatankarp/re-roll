import { describe, expect, it } from "vitest";
import { buildGlossary } from "../engine/tools/glossary.ts";
import { GLOSSARY_TERMS } from "../plugins/systems/dnd5.5e/core/glossary.ts";
import {
  ConditionSchema,
  DAMAGE_TYPES,
} from "../plugins/systems/dnd5.5e/core/schemas.ts";

// Every heading, file and sentence here is invented.
describe("the glossary index", () => {
  const terms = [
    { id: "condition:wobbly", entity: "condition/wobbly" },
    { id: "rule:luck", entity: "rule-term/lucks-edge" },
    { id: "rule:nowhere", entity: "rule-term/nowhere" },
  ];
  const entity = (id: string, library: string[]) => ({
    id,
    file: `${id.slice(id.indexOf(":") + 1, id.indexOf("/"))}s/${id.slice(id.indexOf("/") + 1)}.yaml`,
    library,
  });

  it("takes each term's entity from the best book that has it, with the section it describes", () => {
    const glossary = buildGlossary(
      "test",
      terms,
      ["first", "second"],
      [
        entity("first:rule-term/lucks-edge", ["first/0100-luck"]),
        entity("second:condition/wobbly", ["second/0200-terms#wobbly"]),
        entity("second:rule-term/lucks-edge", ["second/0201-luck"]),
        entity("third:rule-term/nowhere", ["third/0300-nowhere"]), // not a glossary book
        entity("first:condition/sideways", ["first/0001-sideways"]),
      ],
    );
    expect(glossary).toEqual({
      system: "test",
      terms: {
        "condition:wobbly": {
          book: "second",
          file: "0200-terms.md",
          entity: "conditions/wobbly.yaml",
        },
        "rule:luck": {
          book: "first",
          file: "0100-luck.md",
          entity: "rule-terms/lucks-edge.yaml",
        },
      },
      missing: ["rule:nowhere"],
    });
  });

  it("lists every term as missing with no books", () => {
    expect(buildGlossary("test", terms, [], []).missing).toHaveLength(3);
  });

  it("covers every condition and damage type the D&D plugin knows, once each", () => {
    const ids = GLOSSARY_TERMS.map((term) => term.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const condition of ConditionSchema.options) {
      expect(ids).toContain(`condition:${condition}`);
    }
    for (const type of DAMAGE_TYPES) expect(ids).toContain(`damage:${type}`);
    expect(ids).toContain("mastery:slow"); // the slowed tactic's
    expect(
      GLOSSARY_TERMS.every((term) => /^[a-z-]+\/[a-z0-9-]+$/.test(term.entity)),
    ).toBe(true);
    expect(GLOSSARY_TERMS.every((term) => term.words.length > 0)).toBe(true);
  });
});
