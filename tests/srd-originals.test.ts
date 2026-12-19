import { describe, expect, it } from "vitest";
import {
  srdOriginals,
  srdOwners,
} from "../plugins/systems/dnd5.5e/core/import/srd.ts";

// Ids shaped like the SRD's and the core books', names only.
const IDS = [
  "srd52:monster/axe-beak",
  "monster-manual:monster/axe-beak",
  "srd52:monster/wolf",
  "phb:monster/wolf",
  "monster-manual:monster/wolf",
  "srd52:species/halfling",
  "phb:species/halfling",
  "srd52:class/barbarian",
  "phb:class/barbarian",
  "phb:feature/barbarian-rage",
  "phb:feature/barbarian-barbarian-subclass",
  "phb:subclass/barbarian-path-of-the-berserker",
  "phb:feature/barbarian-path-of-the-berserker-frenzy",
  "phb:feature/monk-evasion",
  "phb:feature/rogue-evasion",
  "xanathars-guide:monster/axe-beak",
  "heroes-of-faerun:item/axe-beak",
];

describe("an SRD entry's core book originals", () => {
  const owners = srdOwners(
    [
      {
        id: "srd52:class/barbarian",
        levels: [
          { grants: ["srd52:feature/rage"] },
          { grants: ["srd52:feature/barbarian-subclass"] },
        ],
      },
      {
        id: "srd52:class/monk",
        levels: [{ grants: ["srd52:feature/evasion"] }],
      },
      {
        id: "srd52:class/rogue",
        levels: [{ grants: ["srd52:feature/evasion"] }],
      },
    ],
    [
      {
        id: "srd52:subclass/path-of-the-berserker",
        class: "srd52:class/barbarian",
        levels: [{ grants: ["srd52:feature/frenzy"] }],
      },
    ],
  );
  const originals = srdOriginals(IDS, owners);

  it("are the core books' entries with its kind and tail", () => {
    expect(originals("srd52:monster/axe-beak")).toEqual([
      "monster-manual:monster/axe-beak",
    ]);
    expect(originals("srd52:species/halfling")).toEqual([
      "phb:species/halfling",
    ]);
    // The PHB prints some beasts' stat blocks as the Monster Manual does.
    expect(originals("srd52:monster/wolf")).toEqual([
      "phb:monster/wolf",
      "monster-manual:monster/wolf",
    ]);
  });

  it("carry the class's and subclass's names the SRD's ids leave out", () => {
    expect(owners.get("srd52:feature/frenzy")).toEqual([
      "barbarian-path-of-the-berserker",
    ]);
    expect(originals("srd52:feature/rage")).toEqual([
      "phb:feature/barbarian-rage",
    ]);
    expect(originals("srd52:feature/barbarian-subclass")).toEqual([
      "phb:feature/barbarian-barbarian-subclass",
    ]);
    expect(originals("srd52:subclass/path-of-the-berserker")).toEqual([
      "phb:subclass/barbarian-path-of-the-berserker",
    ]);
    expect(originals("srd52:feature/frenzy")).toEqual([
      "phb:feature/barbarian-path-of-the-berserker-frenzy",
    ]);
  });

  it("are each class's, for a feature the SRD prints once for several", () => {
    expect(originals("srd52:feature/evasion")).toEqual([
      "phb:feature/monk-evasion",
      "phb:feature/rogue-evasion",
    ]);
  });

  it("are none for another book's entry, or an SRD entry no core book prints", () => {
    expect(originals("monster-manual:monster/axe-beak")).toEqual([]);
    expect(originals("xanathars-guide:monster/axe-beak")).toEqual([]);
    expect(originals("srd52:monster/owlbear")).toEqual([]);
    expect(srdOriginals(IDS)("srd52:feature/rage")).toEqual([]);
  });
});
