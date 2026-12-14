import { describe, expect, it } from "vitest";
import {
  parseMonstersFromHtml,
  proficiencyFor,
} from "../plugins/systems/dnd5.5e/core/import/monsters.ts";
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
  "lib:spell/many-shapes": {
    id: "lib:spell/many-shapes",
    name: "Many Shapes",
    level: 9,
    school: "transmutation",
    classes: [],
    castingTime: "Action",
    range: "Self",
    components: "V",
    duration: { concentration: true, minutes: 60 },
    text: "Shapes.",
    automation: "full",
    activation: {
      cost: ["action", "slot"],
      targeting: { self: true },
      resolution: {
        kind: "automatic",
        effects: [
          {
            kind: "polymorph",
            duration: { concentration: true, minutes: 60 },
            forms: { except: ["construct", "undead"] },
            keep: ["mind", "spells"],
          },
        ],
      },
    },
  },
  "lib:spell/beast-bond": {
    id: "lib:spell/beast-bond",
    name: "Beast Bond",
    level: 1,
    school: "enchantment",
    classes: [],
    castingTime: "Action",
    range: "30 feet",
    components: "V",
    duration: { minutes: 1440 },
    text: "A bond.",
    automation: "full",
    activation: {
      cost: ["action", "slot"],
      targeting: {
        creatures: 1,
        range: 30,
        side: "enemy",
        creatureTypes: ["beast"],
      },
      resolution: {
        kind: "save",
        ability: "wis",
        dc: { add: [{ kind: "spellSaveDc" }] },
        onFail: [
          {
            kind: "applyCondition",
            condition: "charmed",
            duration: { minutes: 1440 },
          },
        ],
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
  it("casts a shape spell limited to some forms with only those, and leaves out a spell limited to a kind no type names", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Spellcasting",
        "The brute casts one of the following spells, using Wisdom as the spellcasting ability (spell save DC 15):",
      )}<p>1/Day Each: Many Shapes (Beast or Humanoid form only, no Temporary Hit Points gained from the spell, and no Concentration or Temporary Hit Points required to maintain the spell), Beast Bond (snakes only)</p>`,
    );
    expect(resolutionOf(monster, "Many Shapes")).toMatchObject({
      effects: [
        {
          kind: "polymorph",
          duration: { minutes: 60 },
          forms: { types: ["beast", "humanoid"] },
          tempHp: false,
        },
      ],
    });
    expect(
      resolutionOf(monster, "Many Shapes")?.kind === "automatic" &&
        resolutionOf(monster, "Many Shapes"),
    ).not.toMatchObject({ effects: [{ duration: { concentration: true } }] });
    expect(resolutionOf(monster, "Beast Bond")).toBeUndefined();
  });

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

  it("marks a resistance or immunity printed against nonmagical attacks only, and leaves the other parts plain", () => {
    const monster = parse(
      `${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}`,
      "<p><strong>Damage Resistances</strong> cold; bludgeoning, piercing, and slashing from nonmagical attacks that aren’t silvered</p><p><strong>Damage Immunities</strong> poison; slashing from nonmagical attacks</p>",
    );
    const defences = monster.passives.flatMap((passive) =>
      passive.kind === "modifier" ? [passive.modifier] : [],
    );
    expect(defences).toEqual([
      { kind: "resistance", damage: "bludgeoning", nonmagical: true },
      { kind: "resistance", damage: "cold" },
      { kind: "resistance", damage: "piercing", nonmagical: true },
      { kind: "resistance", damage: "slashing", nonmagical: true },
      { kind: "immunity", damage: "poison" },
      { kind: "immunity", damage: "slashing", nonmagical: true },
    ]);
  });

  describe("immunity a success leaves", () => {
    const immunity = (minutes: number, kin = false) => ({
      kind: "modifier",
      modifier: { kind: "areaImmunity", ...(kin ? { kin: true } : {}) },
      duration: { minutes },
    });

    it("keeps a success's immunity to one creature's action for 24 hours, as a banshee's Horrify", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Horrify",
          "Wisdom Saving Throw: DC 13, each creature in a 60-foot Emanation originating from the brute that can see it. Failure: The target has the Frightened condition until the start of the brute’s next turn. Success: The target is immune to this brute’s Horrify for 24 hours.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Horrify");
      expect(resolution?.kind === "save" && resolution.onSuccess).toEqual([
        immunity(1440),
      ]);
      expect(resolution?.kind === "save" && resolution.onFail).toEqual([
        expect.objectContaining({ condition: "frightened" }),
      ]);
    });

    it("keeps it against every creature of the stat block for 1 hour when it names all of them, as the yeti's Chilling Gaze", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Chilling Gaze",
          "Constitution Saving Throw: DC 13, one creature the brute can see within 30 feet. Failure: The target has the Frightened condition until the start of the brute’s next turn. Success: The target is immune to the Chilling Gaze of all brutes for 1 hour.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Chilling Gaze");
      expect(resolution?.kind === "save" && resolution.onSuccess).toEqual([
        immunity(60, true),
      ]);
    });

    it("reads an older book's sentence for it, as a leucrotta's Stench of all of its kind", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Stench",
          "Each creature within 10 feet of the brute must succeed on a DC 12 Constitution saving throw or be poisoned until the start of the creature’s next turn. On a successful saving throw, the creature is immune to the Stench of all brutes for 1 hour.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Stench");
      expect(resolution?.kind === "save" && resolution.onSuccess).toEqual([
        immunity(60, true),
      ]);
      expect(resolution?.kind === "save" && resolution.onFail).toEqual([
        expect.objectContaining({ condition: "poisoned" }),
      ]);
    });

    it("keeps it from a hit's save, as a werewolf's curse", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Bite",
          "Melee Attack Roll: +5, reach 5 ft. Hit: 6 (1d8 + 2) Piercing damage. If the target is a Humanoid, it is subjected to the following effect. Constitution Saving Throw: DC 12. Failure: The target has the Poisoned condition for 1 hour. Success: The target is immune to this brute’s curse for 24 hours.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Bite");
      expect(
        resolution?.kind === "attack" && resolution.onHitSave?.onSuccess,
      ).toEqual([immunity(1440)]);
    });

    it("leaves it on a failure too where the effect ending gives it, as an eidolon's Divine Dread", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Divine Dread",
          "Each creature within 60 feet of the brute that can see it must succeed on a DC 15 Wisdom saving throw or be frightened of it for 1 minute. While frightened in this way, the creature must take the Dash action and move away from the brute by the safest available route on each of its turns. A frightened creature can repeat the saving throw at the end of each of its turns, ending the effect on itself on a success. If a target’s saving throw is successful or the effect ends for it, the target is immune to any brute’s Divine Dread for the next 24 hours.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Divine Dread");
      expect(resolution?.kind === "save" && resolution.onSuccess).toEqual([
        immunity(1440, true),
      ]);
      expect(resolution?.kind === "save" && resolution.onFail).toEqual([
        expect.objectContaining({ condition: "frightened" }),
        immunity(1440, true),
      ]);
    });

    it("reads a possession's end as giving it on either result, as a ghost's Possession", () => {
      const monster = parse(
        `${header("Actions")}${entry(
          "Possession",
          "Charisma Saving Throw: DC 13, one Humanoid the brute can see within 5 feet. Failure: The target is possessed by the brute; the target has the Incapacitated condition. When the possession ends, the brute appears in an unoccupied space within 5 feet of the target, and the target is immune to this brute’s Possession for 24 hours.",
        )}`,
      );
      const resolution = resolutionOf(monster, "Possession");
      expect(resolution?.kind === "save" && resolution.onSuccess).toEqual([
        immunity(1440),
      ]);
      expect(
        resolution?.kind === "save" &&
          resolution.onFail.some(
            (effect) =>
              effect.kind === "modifier" &&
              effect.modifier.kind === "areaImmunity",
          ),
      ).toBe(true);
    });

    it("keeps a trait's aura immunity for the hours printed, not always a day", () => {
      const monster = parse(
        `${header("Traits")}${entry(
          "Stench",
          "Constitution Saving Throw: DC 12, any creature that starts its turn in a 5-foot Emanation originating from the brute. Failure: The target has the Poisoned condition until the start of its next turn. Success: The target is immune to the Stench of all brutes for 1 hour.",
        )}${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}`,
      );
      const aura = monster.passives.find((passive) => passive.kind === "aura");
      expect(
        aura?.kind === "aura" &&
          aura.area.resolution?.kind === "save" &&
          aura.area.resolution.onSuccess,
      ).toEqual([immunity(60, true)]);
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

  it("keeps a Legendary Resistance and use count printed with an in-Domain or no-comma lair number", () => {
    const monster = parse(
      `${header("Traits")}${entry(
        "Legendary Resistance (3/Day, or 4/Day in Domain)",
        "If the brute fails a saving throw, it can choose to succeed instead.",
      )}${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}${header(
        "Legendary Actions",
      )}<p>Legendary Action Uses: 2 (3 in Domain). Immediately after another creature’s turn, the brute can expend a use.</p>${entry(
        "Swing",
        "The brute makes one Club attack.",
      )}`,
    );
    expect(monster.legendaryResistance).toEqual({ perDay: 3, inLair: 4 });
    expect(monster.legendary).toMatchObject({ uses: 2, usesInLair: 3 });
    const lair = parse(
      `${header("Traits")}${entry(
        "Legendary Resistance (4/Day or 5/Day in Lair)",
        "If the brute fails a saving throw, it can choose to succeed instead.",
      )}`,
    );
    expect(lair.legendaryResistance).toEqual({ perDay: 4, inLair: 5 });
  });

  it("makes the first of a comma-listed choice of attacks, and a Teleport a he-pronoun stat block prints", () => {
    const monster = parse(
      `${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}${entry(
        "Kick",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 3 (1d4 + 1) Bludgeoning damage.",
      )}${entry(
        "Blink",
        "The brute teleports, along with any equipment he is wearing and carrying, up to 60 feet to an unoccupied space he can see.",
      )}${header(
        "Legendary Actions",
      )}<p>The brute can take 3 legendary actions, choosing from the options below.</p>${entry(
        "Attack",
        "The brute makes one Kick, Club, or Bite attack.",
      )}${entry("Step", "The brute uses Blink.")}${entry(
        "Prowl",
        "The brute can teleport up to 30 feet to an unoccupied space it can see, and it makes one Club attack.",
      )}`,
    );
    expect(
      monster.legendary?.actions.map((item) => [item.name, item.makes]),
    ).toEqual([
      ["Attack", ["Kick"]],
      ["Step", ["Blink"]],
      ["Prowl", ["Club"]],
    ]);
  });

  it("reads a hit whose damage type ends the sentence without the word damage", () => {
    const monster = parse(
      `${header("Actions")}${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning.")}`,
    );
    expect(resolutionOf(monster, "Club")).toMatchObject({
      kind: "attack",
      damage: [
        { amount: { dice: "1d6", bonus: { base: 1 } }, type: "bludgeoning" },
      ],
    });
  });

  it("reads an en dash minus in the save column as a save without proficiency", () => {
    const dashRow = (name: string, score: number, mod: string) =>
      `<tr><th>${name}</th><td>${String(score)}</td><td>${mod}</td><td>${mod}</td></tr>`;
    const [parsed] = parseMonstersFromHtml(
      block("").replace(
        /<table>[\s\S]*?<\/table>/,
        `<table>${dashRow("Str", 8, "–1")}${dashRow("Dex", 14, "+2")}${dashRow("Con", 12, "+1")}${dashRow("Int", 6, "–2")}${dashRow("Wis", 12, "+1")}${dashRow("Cha", 10, "+0")}</table>`,
      ),
      "my-book",
    );
    expect(MonsterSchema.parse(parsed?.entry).saves).toEqual([]);
  });

  it("works out the Proficiency Bonus from an older stat block's challenge rating", () => {
    const [parsed] = parseMonstersFromHtml(
      block("").replace(
        "<p><strong>CR</strong> 6 (XP 2,300; PB +3)</p>",
        "<p><strong>Challenge</strong> 15 (13,000 XP)</p>",
      ),
      "my-book",
    );
    expect(MonsterSchema.parse(parsed?.entry).proficiency).toBe(5);
    expect(proficiencyFor("1/4")).toBe(2);
    expect(proficiencyFor("4")).toBe(2);
    expect(proficiencyFor("5")).toBe(3);
    expect(proficiencyFor("30")).toBe(9);
  });

  it("counts a Multiattack's limited pick, its twice-routine and an also-sentence as printed", () => {
    const actions = `${entry("Club", "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage.")}${entry(
      "Kick",
      "Melee Attack Roll: +4, reach 5 ft. Hit: 3 (1d4 + 1) Bludgeoning damage.",
    )}`;
    const count = (routine: string) =>
      parsedWithNotes(
        `${header("Actions")}${entry("Multiattack", routine)}${actions}`,
      ).monster.multiattack;
    expect(
      count(
        "The brute makes two attacks, only one of which can be a Kick attack.",
      ),
    ).toBe(2);
    expect(
      count(
        "The brute attacks three times with its club, or twice with its kick.",
      ),
    ).toBe(3);
    expect(
      count(
        "The brute uses Glare, if available. It also makes two Club attacks.",
      ),
    ).toBe(2);
  });

  it("casts with the Spellcasting entry's DC when another entry with its own DC is printed first", () => {
    const monster = parse(
      `${header("Traits")}${entry(
        "Circle Magic",
        "The brute can cast spells using Wisdom as the spellcasting ability (spell save DC 12): Sizzle Dart",
      )}${header("Actions")}${entry(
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

  it("keeps a condition's size gate as its largest size, and a save's one-creature size limit on its targeting", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Shove",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage. If the target is Large or smaller, it has the Prone condition.",
      )}${entry(
        "Snare",
        "Strength Saving Throw: DC 13, one Medium or smaller creature the brute can see within 30 feet. Failure: The target has the Restrained condition until the end of its next turn.",
      )}`,
    );
    expect(resolutionOf(monster, "Shove")).toMatchObject({
      onHit: [{ kind: "applyCondition", condition: "prone", maxSize: "large" }],
    });
    expect(
      monster.actions.find((action) => action.name === "Snare")?.activation
        .targeting,
    ).toMatchObject({ creatures: 1, maxSize: "medium" });
  });

  it("keeps a grapple's size gate on what holds until the grapple ends, and a lead-in's or swallow's size limit on its targeting", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Wrap",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Bludgeoning damage. If the target is a Medium or smaller creature, it has the Grappled condition (escape DC 12). Until the grapple ends, the target has the Blinded and Restrained conditions.",
      )}${entry(
        "Toss",
        "The brute throws a Large or smaller creature Grappled by it to a space it can see within 30 feet of itself. Dexterity Saving Throw: DC 13, the creature thrown. Failure: 4 (1d8) Bludgeoning damage, and the target has the Prone condition.",
      )}${entry(
        "Lasso",
        "One Large or smaller creature that the brute can see within 10 feet of it must succeed on a DC 13 Dexterity saving throw or be grappled (escape DC 13). Until this grapple ends, the target is restrained.",
      )}${header("Bonus Actions")}${entry(
        "Swallow",
        "The brute swallows a Medium or smaller target it is grappling. While swallowed, the target isn’t Grappled but has the Blinded and Restrained conditions.",
      )}`,
    );
    expect(resolutionOf(monster, "Wrap")).toMatchObject({
      onHit: [
        { condition: "grappled", maxSize: "medium" },
        { condition: "blinded", maxSize: "medium" },
        { condition: "restrained", maxSize: "medium" },
      ],
    });
    const targeting = (name: string) =>
      monster.actions.find((action) => action.name === name)?.activation
        .targeting;
    expect(targeting("Toss")).toMatchObject({ creatures: 1, maxSize: "large" });
    expect(targeting("Lasso")).toMatchObject({
      creatures: 1,
      maxSize: "large",
    });
    expect(targeting("Swallow")).toMatchObject({
      targetConditions: ["grappled"],
      maxSize: "medium",
    });
  });

  it("keeps a save's creature-type limit: only those types, or those types left out", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Haunt",
        "Charisma Saving Throw: DC 13, one Humanoid the brute can see within 5 feet. Failure: The target has the Incapacitated condition until the end of its next turn.",
      )}${entry(
        "Croon",
        "Wisdom Saving Throw: DC 11, each Humanoid and Giant in a 30-foot Emanation originating from the brute. Failure: The target has the Charmed condition until the end of its next turn.",
      )}${entry(
        "Wail",
        "Constitution Saving Throw: DC 15, up to three creatures within 60 feet of the brute that aren’t Constructs or Undead. Failure: 6 (1d12) Psychic damage, and the target has the Frightened condition until the start of the brute’s next turn.",
      )}${entry(
        "Visage",
        "Wisdom Saving Throw: DC 13, each creature in a 30-foot Cone that can see the brute and isn’t an Undead. Failure: The target has the Frightened condition until the start of the brute’s next turn.",
      )}`,
    );
    const activation = (name: string) =>
      monster.actions.find((action) => action.name === name)?.activation;
    expect(activation("Haunt")?.targeting).toMatchObject({
      creatures: 1,
      creatureTypes: ["humanoid"],
    });
    expect(activation("Croon")?.targeting).toMatchObject({
      area: { shape: "emanation" },
      creatureTypes: ["humanoid", "giant"],
    });
    expect(activation("Wail")?.targeting).not.toHaveProperty("creatureTypes");
    expect(activation("Wail")?.resolution).toMatchObject({
      edges: [{ creatureTypes: ["construct", "undead"], roll: "immune" }],
    });
    expect(activation("Visage")?.resolution).toMatchObject({
      edges: [{ creatureTypes: ["undead"], roll: "immune" }],
    });
  });

  it("reads an older hit's save rider as a save on the hit, with its size or creature-type gate", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Sting",
        "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) piercing damage, and the target must succeed on a DC 12 Constitution saving throw or become poisoned for 1 minute. The target can repeat the saving throw at the end of each of its turns, ending the effect on itself on a success.",
      )}${entry(
        "Stomp",
        "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) bludgeoning damage. If the target is a Large or smaller creature, it must succeed on a DC 13 Strength saving throw or be knocked prone.",
      )}${entry(
        "Chill",
        "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) cold damage. If the target is a creature other than an Undead, it must succeed on a DC 11 Constitution saving throw or be paralyzed until the end of its next turn.",
      )}`,
    );
    expect(resolutionOf(monster, "Sting")).toMatchObject({
      damage: [{ amount: { dice: "1d6" }, type: "piercing" }],
      onHitSave: {
        ability: "con",
        dc: { base: 12 },
        onFail: [
          {
            kind: "applyCondition",
            condition: "poisoned",
            duration: { minutes: 1 },
            repeatSave: true,
          },
        ],
      },
    });
    expect(resolutionOf(monster, "Stomp")).toMatchObject({
      onHitSave: {
        ability: "str",
        onFail: [
          { kind: "applyCondition", condition: "prone", maxSize: "large" },
        ],
      },
    });
    expect(resolutionOf(monster, "Chill")).toMatchObject({
      onHitSave: { exempt: ["undead"] },
    });
  });

  it("leaves out an older hit's save rider that only follows a charge or holds until a grapple ends", () => {
    const { monster, notes } = parsedWithNotes(
      `${header("Actions")}${entry(
        "Gore",
        "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) piercing damage. If the brute moved at least 20 feet straight toward the target immediately before the hit, the target takes an extra 3 (1d6) piercing damage, and the target must succeed on a DC 13 Strength saving throw or be knocked prone.",
      )}${entry(
        "Grip",
        "Melee Weapon Attack: +4 to hit, reach 5 ft., one target. Hit: 4 (1d6 + 1) bludgeoning damage. If the target is Large or smaller, it is grappled (escape DC 12), and it must succeed on a DC 12 Strength saving throw or be restrained until this grapple ends.",
      )}`,
    );
    expect(resolutionOf(monster, "Gore")).not.toHaveProperty("onHitSave");
    expect(resolutionOf(monster, "Grip")).not.toHaveProperty("onHitSave");
    expect(notes).toContain("partial: Gore: left out a nested save");
  });

  it("gives a hit's save rider only to the creature type its gate names", () => {
    const monster = parse(
      `${header("Actions")}${entry(
        "Bite",
        "Melee Attack Roll: +4, reach 5 ft. Hit: 4 (1d6 + 1) Piercing damage. If the target is a Humanoid, it is subjected to the following effect. Constitution Saving Throw: DC 12. Failure: The target is cursed. Success: The target is immune to this brute's curse for 24 hours.",
      )}`,
    );
    expect(resolutionOf(monster, "Bite")).toMatchObject({
      onHitSave: { ability: "con", dc: { base: 12 }, only: ["humanoid"] },
    });
  });

  it("gives no Bonus Action Hide that only works in Dim Light or Darkness", () => {
    const monster = parse(
      `${header("Bonus Actions")}${entry(
        "Shadow Step",
        "While in Dim Light or Darkness, the brute takes the Hide action.",
      )}${entry("Slip", "The brute takes the Disengage action.")}`,
    );
    expect(monster.passives).toEqual([
      { kind: "bonusTactics", tactics: ["disengage"] },
    ]);
  });
});
