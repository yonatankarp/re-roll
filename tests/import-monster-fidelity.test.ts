import { describe, expect, it } from "vitest";
import { parseMonstersFromHtml } from "../plugins/systems/dnd5.5e/core/import/monsters.ts";
import {
  type Monster,
  MonsterSchema,
} from "../plugins/systems/dnd5.5e/core/schemas.ts";

// Stat blocks and a spell made up for these tests, in the shapes books print.
const row = (name: string, score: number) => {
  const mod = Math.floor((score - 10) / 2);
  return `<tr><th>${name}</th><td>${String(score)}</td><td>${String(mod)}</td><td>${String(mod)}</td></tr>`;
};

function block(paragraphs: string, extra = ""): string {
  return `<div class="stat-block">
    <h3>Test Brute</h3>
    <p>Medium Humanoid, Neutral</p>
    <p><strong>AC</strong> 12</p>
    <p><strong>HP</strong> 40 (9d8)</p>
    <p><strong>Speed</strong> 30 ft.</p>
    <table>${row("Str", 10)}${row("Dex", 14)}${row("Con", 12)}${row("Int", 18)}${row("Wis", 12)}${row("Cha", 10)}</table>
    ${extra}
    <p><strong>CR</strong> 6 (XP 2,300; PB +3)</p>
    ${paragraphs}
  </div>`;
}

const entry = (label: string, text: string): string =>
  `<p><strong><em>${label}.</em></strong> ${text}</p>`;
const header = (title: string): string =>
  `<p class="monster-header">${title}</p>`;

const spells: Record<string, unknown> = {
  "lib:spell/ember-burst": {
    id: "lib:spell/ember-burst",
    name: "Ember Burst",
    level: 3,
    school: "evocation",
    classes: [],
    castingTime: "Action",
    range: "120 feet",
    components: "V, S",
    duration: "instantaneous",
    text: "Sparks.",
    automation: "full",
    activation: {
      cost: ["action", "slot"],
      targeting: {
        area: { shape: "sphere", radius: 20 },
        range: 120,
        side: "enemy",
      },
      resolution: {
        kind: "save",
        ability: "dex",
        dc: { add: [{ kind: "spellSaveDc" }] },
        damage: [{ amount: { dice: "6d6" }, type: "fire" }],
        onSuccessDamage: "half",
      },
    },
  },
  "lib:spell/sizzle-dart": {
    id: "lib:spell/sizzle-dart",
    name: "Sizzle Dart",
    level: 2,
    school: "evocation",
    classes: [],
    castingTime: "Action",
    range: "90 feet",
    components: "V, S",
    duration: "instantaneous",
    text: "Acid.",
    automation: "full",
    activation: {
      cost: ["action", "slot"],
      targeting: { creatures: 1, range: 90, side: "enemy" },
      resolution: {
        kind: "attack",
        attack: { type: "spell" },
        damage: [{ amount: { dice: "4d4" }, type: "acid" }],
        onHit: [
          {
            kind: "modifier",
            modifier: {
              kind: "lingeringDamage",
              when: "turnEnd",
              damage: [{ amount: { dice: "2d4" }, type: "acid" }],
              once: true,
            },
            duration: { until: "yourNextTurnEnd" },
          },
        ],
      },
    },
    upcast: { perSlotLevel: { addDice: "1d4" } },
  },
  "lib:spell/twin-wave": {
    id: "lib:spell/twin-wave",
    name: "Twin Wave",
    level: 5,
    school: "evocation",
    classes: [],
    castingTime: "Action",
    range: "Self",
    components: "V",
    duration: "instantaneous",
    text: "A wave.",
    automation: "full",
    activation: {
      cost: ["action", "slot"],
      targeting: {
        area: { shape: "emanation", radius: 30 },
        range: "self",
        side: "enemy",
      },
      resolution: {
        kind: "save",
        ability: "con",
        dc: { add: [{ kind: "spellSaveDc" }] },
        damage: [
          { amount: { dice: "3d6" }, type: "thunder" },
          {
            amount: { dice: "3d6" },
            type: "radiant",
            types: ["radiant", "necrotic"],
          },
        ],
        onSuccessDamage: "half",
      },
    },
  },
};

function parse(paragraphs: string, extra = ""): Monster {
  const [parsed] = parseMonstersFromHtml(
    block(paragraphs, extra),
    "my-book",
    Object.keys(spells),
    (id) => spells[id],
  );
  return MonsterSchema.parse(parsed?.entry);
}

function parsedWithNotes(paragraphs: string): {
  readonly monster: Monster;
  readonly notes: readonly string[];
} {
  const [parsed] = parseMonstersFromHtml(block(paragraphs), "my-book");
  return {
    monster: MonsterSchema.parse(parsed?.entry),
    notes: parsed?.notes ?? [],
  };
}

const resolutionOf = (monster: Monster, name: string) =>
  monster.actions.find((action) => action.name === name)?.activation.resolution;

describe("monster stat blocks read as printed", () => {
  it("casts with the DC of a Spellcasting entry printed after the action that points at it", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Ember Volley (Recharge 5–6)",
        "The brute casts Ember Burst, using the same spellcasting ability as Spellcasting.",
      )}${entry(
        "Spellcasting",
        "The brute casts one of the following spells, using Intelligence as the spellcasting ability (spell save DC 15):",
      )}<p>At Will: Ember Burst</p>`,
    );
    const volley = monster.actions.find((action) => action.recharge === 5);
    expect(volley?.activation.resolution).toMatchObject({
      kind: "save",
      dc: { base: 15 },
    });
  });

  it("grows a spell's lingering damage with the higher level it's cast at", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Spellcasting",
        "The brute casts one of the following spells, using Intelligence as the spellcasting ability (spell save DC 15, +7 to hit with spell attacks):",
      )}<p>At Will: Sizzle Dart (level 4 version)</p>`,
    );
    expect(resolutionOf(monster, "Sizzle Dart")).toMatchObject({
      attack: { type: "spell", flatBonus: 7 },
      damage: [{ amount: { dice: "6d4" } }],
      onHit: [
        { modifier: { damage: [{ amount: { dice: "4d4" }, type: "acid" }] } },
      ],
    });
  });

  it("casts a spell with the damage type its list names, of the ones the spell lets the caster pick", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Spellcasting",
        "The brute casts one of the following spells, using Intelligence as the spellcasting ability (spell save DC 15):",
      )}<p>1/Day Each: Twin Wave (Necrotic)</p>`,
    );
    const wave = resolutionOf(monster, "Twin Wave");
    expect(wave && "damage" in wave ? wave.damage : []).toEqual([
      { amount: { dice: "3d6" }, type: "thunder" },
      { amount: { dice: "3d6" }, type: "necrotic" },
    ]);
  });

  it("reads an older Regeneration that prints hit points in lowercase", () => {
    const { monster } = parsedWithNotes(
      `${entry(
        "Regeneration",
        "The brute regains 10 hit points at the start of its turn. If the brute takes acid or fire damage, this trait doesn’t function at the start of its next turn.",
      )}${header("Actions")}${entry("Club", "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) bludgeoning damage.")}`,
    );
    expect(monster.passives).toContainEqual({
      kind: "regeneration",
      hp: 10,
      stoppedBy: ["acid", "fire"],
    });
  });

  it("lets go of a grapple a failed save says the target no longer has", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Fling",
        "Strength Saving Throw: DC 15, one creature Grappled by the brute. Failure: 11 (2d10) Thunder damage. The target no longer has the Grappled condition and has the Stunned condition until the end of its next turn. Success: Half damage only.",
      )}`,
    );
    expect(resolutionOf(monster, "Fling")).toMatchObject({
      onFail: [
        { kind: "removeCondition", condition: "grappled" },
        { condition: "stunned", duration: { until: "itsNextTurnEnd" } },
      ],
    });
    const fling = resolutionOf(monster, "Fling");
    expect(fling?.kind === "save" ? fling.onFail : []).toHaveLength(2);
  });

  it("gives Blindsight for a minute from a scanning Bonus Action", () => {
    const { monster, notes } = parsedWithNotes(
      `${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}${header("Bonus Actions")}${entry(
        "Deep Scan",
        "The brute gains Blindsight to a range of 30 feet. Thin walls don’t stop it. This benefit lasts for 1 minute or until the brute has the Blinded condition.",
      )}`,
    );
    expect(resolutionOf(monster, "Deep Scan")).toMatchObject({
      effects: [
        {
          modifier: { kind: "sense", sense: "blindsight", feet: 30 },
          duration: { minutes: 1 },
        },
      ],
    });
    expect(notes).toContain(
      "partial: Deep Scan: left out seeing through thin walls and its end when Blinded",
    );
  });

  it("gives Disadvantage on the target's next attack roll until a turn ends", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Bash",
        "Melee Attack Roll: +7, reach 5 ft. Hit: 13 (2d8 + 4) Bludgeoning damage, and the target has Disadvantage on the next attack roll it makes before the end of its next turn.",
      )}${entry(
        "Jeer",
        "Wisdom Saving Throw: DC 14, one creature within 60 feet. Failure: 10 (3d6) Psychic damage, and the creature has Disadvantage on its next attack roll before the start of the brute’s next turn. Success: Half damage only.",
      )}`,
    );
    const once = { kind: "disadvantage", on: "attacks", once: true };
    expect(resolutionOf(monster, "Bash")).toMatchObject({
      onHit: [{ modifier: once, duration: { until: "itsNextTurnEnd" } }],
    });
    expect(resolutionOf(monster, "Jeer")).toMatchObject({
      onFail: [{ modifier: once, duration: { until: "yourNextTurnStart" } }],
    });
  });

  it("reads an Exhaustion immunity as no Exhaustion", () => {
    const monster = parse(
      `${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}`,
      "<p><strong>Immunities</strong> Poison; Exhaustion, Poisoned</p>",
    );
    expect(monster.passives).toContainEqual({ kind: "noExhaustion" });
    expect(monster.passives).toContainEqual({
      kind: "conditionImmunity",
      condition: "poisoned",
    });
  });

  it("counts the attacks of the first routine when the other uses an action three times", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Multiattack",
        "The brute makes one Club attack and one Kick attack, or it uses Zap three times.",
      )}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}${entry(
        "Kick",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 3 (1d4 + 1) Bludgeoning damage.",
      )}`,
    );
    expect(monster.multiattack).toBe(2);
  });

  it("holds a condition until the end of the target's own next turn", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Stomp",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage, and the target has the Stunned condition until the end of its next turn.",
      )}${entry(
        "Glare",
        "Wisdom Saving Throw: DC 12, one creature within 30 feet. Failure: The target has the Frightened condition until the start of the brute’s next turn.",
      )}`,
    );
    expect(resolutionOf(monster, "Stomp")).toMatchObject({
      onHit: [{ condition: "stunned", duration: { until: "itsNextTurnEnd" } }],
    });
    expect(resolutionOf(monster, "Glare")).toMatchObject({
      onFail: [
        { condition: "frightened", duration: { until: "yourNextTurnStart" } },
      ],
    });
  });

  it("reads a range printed in feet, and a long range with Disadvantage beyond the normal one", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Spark Bolt",
        "Ranged Attack Roll: +5, range 90 feet. Hit: 7 (2d6) Lightning damage.",
      )}${entry(
        "Pebble",
        "Ranged Attack Roll: +5, range 30/90 ft. Hit: 5 (1d6 + 2) Bludgeoning damage.",
      )}`,
    );
    const range = (name: string) => {
      const targeting = monster.actions.find((action) => action.name === name)
        ?.activation.targeting;
      return targeting && "range" in targeting ? targeting.range : null;
    };
    expect(range("Spark Bolt")).toBe(90);
    expect(range("Pebble")).toBe(90);
    expect(resolutionOf(monster, "Pebble")).toMatchObject({
      attack: { normalRange: 30 },
    });
    expect(resolutionOf(monster, "Spark Bolt")).not.toHaveProperty(
      "attack.normalRange",
    );
  });

  it("reads an older Spell Attack as a spell attack", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Hex Bolt",
        "Ranged Spell Attack: +6 to hit, range 60 ft., one target. Hit: 9 (2d8) necrotic damage.",
      )}${entry(
        "Claw",
        "Melee Weapon Attack: +6 to hit, reach 5 ft., one target. Hit: 7 (1d8 + 3) slashing damage.",
      )}`,
    );
    expect(resolutionOf(monster, "Hex Bolt")).toMatchObject({
      attack: { type: "spell", flatBonus: 6 },
    });
    expect(resolutionOf(monster, "Claw")).toMatchObject({
      attack: { type: "weapon" },
    });
  });

  it("lowers the Hit Point maximum by a failed save's damage", () => {
    const { monster, notes } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Wither",
        "Constitution Saving Throw: DC 13, one creature within 5 feet. Failure: 9 (2d8) Necrotic damage, and the target’s Hit Point maximum decreases by an amount equal to the damage taken.",
      )}${entry(
        "Sap",
        "Constitution Saving Throw: DC 13, one creature within 5 feet. Failure: 9 (2d8) Psychic damage. Success: Half damage. Failure or Success: The target’s Hit Point maximum decreases by an amount equal to the damage taken.",
      )}${entry(
        "Gnaw",
        "Constitution Saving Throw: DC 13, one creature within 5 feet. Failure: 4 (1d4 + 2) Piercing damage plus 7 (2d6) Necrotic damage. The target’s Hit Point maximum decreases by an amount equal to the Necrotic damage taken.",
      )}`,
    );
    expect(resolutionOf(monster, "Wither")).toMatchObject({
      onFail: [{ kind: "drainMaxHp" }],
    });
    expect(resolutionOf(monster, "Sap")).toMatchObject({
      onFail: [{ kind: "drainMaxHp" }],
      onSuccess: [],
    });
    expect(notes).toContain(
      "partial: Sap: left out the Hit Point maximum drain on a success",
    );
    // The drain takes all the damage dealt, so one of a single type among others is left out.
    expect(resolutionOf(monster, "Gnaw")).toMatchObject({ onFail: [] });
    expect(notes).toContain(
      "partial: Gnaw: left out a Hit Point maximum drain by one damage type",
    );
  });

  it("reads an older Parry and Uncanny Dodge as reactions to a hit", () => {
    const { monster, notes } = parsedWithNotes(
      `${header("Actions")}${entry("Club", "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) bludgeoning damage.")}${header("Reactions")}${entry(
        "Parry",
        "The brute adds 3 to its AC against one melee attack that would hit it. To do so, the brute must see the attacker and be wielding a melee weapon.",
      )}${entry(
        "Uncanny Dodge",
        "The brute halves the damage that it takes from an attack that hits it. The brute must be able to see the attacker.",
      )}`,
    );
    expect(notes).toEqual([]);
    const reaction = (name: string) =>
      monster.actions.find((action) => action.name === name)?.activation;
    expect(reaction("Parry")).toMatchObject({
      cost: ["reaction"],
      trigger: { hitByAttack: true, melee: true },
      resolution: { effects: [{ kind: "acAgainstHit", bonus: 3 }] },
    });
    expect(reaction("Uncanny Dodge")).toMatchObject({
      trigger: { hitByAttack: true },
      resolution: { effects: [{ kind: "reduceDamage", halve: true }] },
    });
    expect(reaction("Uncanny Dodge")?.trigger).not.toHaveProperty("melee");
  });

  it("stops the target's Speed after a hit until its next turn ends", () => {
    const { monster } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Anchor Slam",
        "Melee Attack Roll: +7, reach 10 ft. Hit: 15 (2d10 + 4) Bludgeoning damage, and the target’s Speed is reduced to 0 until the end of its next turn.",
      )}`,
    );
    expect(resolutionOf(monster, "Anchor Slam")).toMatchObject({
      onHit: [
        {
          kind: "modifier",
          modifier: { kind: "actionLimit", speed: "none" },
          duration: { until: "itsNextTurnEnd" },
        },
      ],
    });
  });
});
