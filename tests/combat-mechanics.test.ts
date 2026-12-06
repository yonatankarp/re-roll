import {
  type Decision,
  type Frame,
  PLAYER_ACTOR,
  type SystemEvent,
} from "#sdk";
import { describe, expect, it } from "vitest";
import { loadAdventure } from "../app/cli/load-adventure.ts";
import { type Dice, createDice, rngFromSeed } from "../engine/kernel/dice.ts";
import { replayInputs } from "../engine/run/save.ts";
import type { Input } from "../engine/kernel/events.ts";
import { AWAIT_FRAME } from "../engine/kernel/system.ts";
import { type RunContext, startRun, step } from "../engine/run/turn.ts";
import {
  type Context,
  MOVE,
  choosePolicy,
  damageEvents,
  effectEnds,
  nextDndDecision,
  runAttackRoll,
  runTakeAction,
  runLingeringTick,
  startCombat,
} from "../plugins/systems/dnd5.5e/core/combat.ts";
import { STAND_OFF_ROUNDS } from "../plugins/systems/dnd5.5e/core/combat/turn.ts";
import {
  PASS,
  STAY,
  encodeOption,
  parseOption,
} from "../plugins/systems/dnd5.5e/core/combat/ids.ts";
import {
  codeKeys,
  coverBetween,
  distanceFeet,
  openedCorners,
  placeSides,
  reachableSquares,
  wallSet,
} from "../plugins/systems/dnd5.5e/core/grid.ts";
import {
  coverFor,
  darkvisionOf,
  lightAt,
  seeing,
  terrainOf,
} from "../plugins/systems/dnd5.5e/core/sight.ts";
import { dndUi } from "../plugins/systems/dnd5.5e/ui/index.ts";
import {
  leafEvents,
  resolveAction,
  rollSave,
} from "../plugins/systems/dnd5.5e/core/combat/effects.ts";
import { provokers } from "../plugins/systems/dnd5.5e/core/combat/movement.ts";
import {
  hasFlag,
  moveSquares,
  rollBonus,
} from "../plugins/systems/dnd5.5e/core/combat/queries.ts";
import { stepToward } from "../plugins/systems/dnd5.5e/core/policy.ts";
import { partySight } from "../plugins/systems/dnd5.5e/core/fog.ts";
import {
  blockedSquares,
  thornHits,
  thornKeys,
  zonesOf,
} from "../plugins/systems/dnd5.5e/core/zones.ts";
import {
  damageToPartyFor,
  makeJudge,
  MOST_PRESSURE,
} from "../plugins/systems/dnd5.5e/core/worth.ts";
import { speedOf, walkSpeed } from "../plugins/systems/dnd5.5e/core/tactics.ts";
import { EASE, easeEvents } from "../plugins/systems/dnd5.5e/core/ease.ts";
import {
  BONUS_DASH,
  withTactics,
} from "../plugins/systems/dnd5.5e/core/actions.ts";
import {
  ActivationSchema,
  type Battlemap,
  BattlemapSchema,
  ClassSchema,
  MonsterSchema,
  PregenSchema,
  SpellSchema,
} from "../plugins/systems/dnd5.5e/core/schemas.ts";
import {
  type Actor,
  type DndState,
  NS,
  StateSchema,
  applyDndEvent,
  cannotHeal,
  dndEvent,
  freshActor,
  hasCondition,
  invisibleTo,
} from "../plugins/systems/dnd5.5e/core/state.ts";
import {
  damageResponses,
  deriveStats,
  saveBonus,
  scaleActivation,
} from "../plugins/systems/dnd5.5e/core/stats.ts";

// Dice that always land the same way, so a result can be stated exactly.
const HIGH: Dice = { below: () => 0, roll: (sides) => sides };
const LOW: Dice = { below: () => 0, roll: () => 1 };

function countingD20s(dice: Dice): { dice: Dice; d20s: () => number } {
  let count = 0;
  return {
    dice: {
      below: (limit) => dice.below(limit),
      roll: (sides) => {
        if (sides === 20) count += 1;
        return dice.roll(sides);
      },
    },
    d20s: () => count,
  };
}

const spell = (slug: string): string => `srd52:spell/${slug}`;
const PERSON = "srd52:monster/person"; // a Humanoid, for Hold Person

function arenaRun(
  base: RunContext,
  extra: Record<string, unknown>,
): RunContext {
  const slots = [4, 3, 3, 3, 3, 2, 2, 1, 1];
  const wizard = ClassSchema.parse(base.content("srd52:class/wizard"));
  const [first] = wizard.levels;
  if (!first) throw new Error("The wizard has no levels");
  const content: Record<string, unknown> = {
    "srd52:class/wizard": {
      ...wizard,
      levels: Array.from({ length: 20 }, (_, index) => ({
        ...(index === 0 ? first : { grants: [], choices: [], scaling: {} }),
        level: index + 1,
        slots,
        scaling: { sneakAttackD6: 3, martialArtsDie: 8, rageDamage: 2 },
      })),
    },
    "srd52:monster/dummy": dummy("srd52:monster/dummy", {}),
    "srd52:monster/person": dummy("srd52:monster/person", {
      creatureType: "humanoid",
    }),
    ...extra,
  };
  return {
    ...base,
    content: (id) =>
      (content[id] as ReturnType<RunContext["content"]>) ?? base.content(id),
    contentIds: () => [
      ...new Set([...base.contentIds(), ...Object.keys(content)]),
    ],
  };
}

function dummy(
  id: string,
  fields: Readonly<Record<string, unknown>>,
): Readonly<Record<string, unknown>> {
  return {
    id,
    name: "Dummy",
    ac: 10,
    hp: 500,
    speed: 30,
    abilities: { str: 10, dex: 10, con: 10, int: 10, wis: 10, cha: 10 },
    proficiency: 2,
    initiative: 0,
    actions: [
      {
        name: "Club",
        activation: {
          cost: ["action"],
          targeting: { creatures: 1, range: 5, side: "enemy" },
          resolution: {
            kind: "attack",
            attack: { type: "weapon", flatBonus: 4 },
            damage: [{ amount: { dice: "1d6" }, type: "bludgeoning" }],
          },
        },
      },
    ],
    ...fields,
  };
}

function hero(
  run: RunContext,
  options: {
    readonly id?: string;
    readonly spells?: readonly string[];
    readonly features?: readonly string[];
    readonly level?: number;
    readonly inventory?: readonly string[];
    readonly hp?: number;
  } = {},
): Actor {
  const pregen = PregenSchema.parse(run.content("srd52:pregen/wizard"));
  const [first] = pregen.build.levels;
  if (!first) throw new Error("The pregen has no levels");
  const answers = [
    { kind: "spells" as const, values: (options.spells ?? []).map(spell) },
    { kind: "features" as const, values: [...(options.features ?? [])] },
  ];
  return freshActor({
    id: options.id ?? PLAYER_ACTOR,
    name: "Hero",
    side: "party",
    source: {
      kind: "character",
      build: {
        ...pregen.build,
        levels: Array.from({ length: options.level ?? 1 }, () => ({
          ...first,
          answers,
        })),
      },
    },
    hp: options.hp ?? 100,
    inventory: [...(options.inventory ?? ["srd52:item/longsword"])],
  });
}

function monster(
  id: string,
  statBlockId = "srd52:monster/dummy",
  hp = 500,
): Actor {
  return freshActor({
    id,
    name: id,
    side: "enemy",
    source: { kind: "monster", statBlockId },
    hp,
    inventory: [],
  });
}

function fight(...actors: readonly Actor[]): DndState {
  return {
    actors: Object.fromEntries(actors.map((actor) => [actor.id, actor])),
    combat: {
      encounter: "arena",
      order: actors.map((actor) => actor.id),
      index: 0,
      round: 1,
    },
  };
}

function contextOf(run: RunContext, state: DndState, dice: Dice): Context {
  return { state, dice, content: run.content, contentIds: run.contentIds };
}

interface Settled {
  readonly state: DndState;
  readonly events: readonly SystemEvent[];
  readonly decisions: readonly Decision[];
}

// A small copy of the kernel's loop, so a whole cast can be followed with chosen dice.
function settle(
  run: RunContext,
  start: DndState,
  frames: readonly Frame[],
  dice: Dice,
  answer: (decision: Decision, state: DndState) => string = (decision) =>
    decision.options[0]?.id ?? "",
): Settled {
  let state = start;
  const events: SystemEvent[] = [];
  const decisions: Decision[] = [];
  const stack = [...frames].reverse();
  for (let top = stack.pop(); top; top = stack.pop()) {
    if (top.kind === AWAIT_FRAME) {
      const { decision } = top.payload as { decision: Decision };
      decisions.push(decision);
      stack.push({
        kind: decision.resume.kind,
        payload: {
          ...decision.resume.payload,
          answer: answer(decision, state),
        },
      });
      continue;
    }
    const definition = run.system.frames[top.kind];
    if (!definition) throw new Error(`Unknown frame ${top.kind}`);
    const result = definition.run(top.payload, contextOf(run, state, dice));
    for (const event of result.events ?? []) {
      events.push(event);
      state = applyDndEvent(state, event);
    }
    stack.push(...[...(result.frames ?? [])].reverse());
  }
  return { state, events, decisions };
}

const act = (actor: string, answer: string): Frame => ({
  kind: `${NS}:takeAction`,
  payload: { actor, answer },
});
const endTurn: Frame = { kind: `${NS}:endTurn`, payload: {} };

function damageOf(events: readonly SystemEvent[], actor?: string): number[] {
  return events.flatMap((event) =>
    event.kind === `${NS}:damaged` &&
    "payload" in event &&
    (actor === undefined || event.payload.actor === actor)
      ? [Number(event.payload.amount)]
      : [],
  );
}

function kinds(events: readonly SystemEvent[]): readonly string[] {
  return events.map((event) => event.kind);
}

function actor(state: DndState, id: string): Actor {
  const found = state.actors[id];
  if (!found) throw new Error(`No actor ${id}`);
  return found;
}

const base = async (): Promise<RunContext> =>
  (await loadAdventure("goblin-ambush")).run;

describe("lingering damage", () => {
  it("ignores a queued tick when the fight has already removed its target", () => {
    const result = runLingeringTick(
      { actor: "gone", sourceId: "spell:test", when: "turnStart" },
      {
        state: { actors: {}, combat: null },
        dice: createDice(rngFromSeed("tick")),
        content: () => undefined,
        contentIds: () => [],
      },
    );
    expect(result).toEqual({});
  });

  it("hits everyone in Moonbeam when it appears and at the end of each of their turns", async () => {
    const run = arenaRun(await base(), {});
    const at = (item: Actor, x: number): Actor => ({
      ...item,
      position: { x, y: 0 },
    });
    const placed = fight(
      at(hero(run, { spells: ["moonbeam"] }), 0),
      at(monster("a"), 3),
      at(monster("b"), 4),
    );
    const start: DndState = placed.combat
      ? {
          ...placed,
          combat: { ...placed.combat, grid: { width: 10, height: 10 } },
        }
      : placed;
    // Every die rolls 1, so saves fail and the 2d10 is exactly 2.
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("moonbeam")}|@3,0`)],
      LOW,
    );
    expect(damageOf(cast.events, "a")).toEqual([2]);
    expect(damageOf(cast.events, "b")).toEqual([2]);
    expect(actor(cast.state, PLAYER_ACTOR).concentratingOn).toBe(
      `spell:${spell("moonbeam")}`,
    );

    const onA: DndState = {
      ...cast.state,
      combat: start.combat && { ...start.combat, index: 1 },
    };
    const tick = settle(run, onA, [endTurn], LOW);
    expect(damageOf(tick.events, "a")).toEqual([2]);
    expect(damageOf(tick.events, "b")).toEqual([]);
    expect(tick.state.combat?.index).toBe(2);

    // A save halves it: the same 2d10 at the highest roll is 20, so 10.
    const saved = settle(run, onA, [endTurn], HIGH);
    expect(damageOf(saved.events, "a")).toEqual([10]);
  });

  it("rolls a higher slot's dice for Moonbeam's later saves too", async () => {
    const run = arenaRun(await base(), {});
    const at = (item: Actor, x: number): Actor => ({
      ...item,
      position: { x, y: 0 },
    });
    const placed = fight(
      at(hero(run, { spells: ["moonbeam"], level: 5 }), 0),
      at(monster("a"), 3),
    );
    const start: DndState = placed.combat
      ? {
          ...placed,
          combat: { ...placed.combat, grid: { width: 10, height: 10 } },
        }
      : placed;
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("moonbeam")}|@3,0|3`)],
      LOW,
    );
    expect(damageOf(cast.events, "a")).toEqual([3]);
    const onA: DndState = {
      ...cast.state,
      combat: start.combat && { ...start.combat, index: 1 },
    };
    expect(damageOf(settle(run, onA, [endTurn], LOW).events, "a")).toEqual([3]);
  });

  // Aimed at the creature, or for a ringed wall so that it stands in the wall itself.
  it.each([
    ["cloudkill", 9, ["fog"], 5],
    ["insect-plague", 9, ["haze"], 5],
    ["incendiary-cloud", 15, ["fog"], 5],
    ["wall-of-fire", 7, ["area", "wall"], 7],
  ])(
    "leaves %s as an area that hurts whoever ends a turn in it",
    async (slug, level, zone, aim) => {
      const run = arenaRun(await base(), {});
      const at = (item: Actor, x: number): Actor => ({
        ...item,
        position: { x, y: 0 },
      });
      const placed = fight(
        at(hero(run, { spells: [slug], level }), 0),
        at(monster("a"), 5),
      );
      const start: DndState = placed.combat
        ? {
            ...placed,
            combat: { ...placed.combat, grid: { width: 12, height: 12 } },
          }
        : placed;
      const cast = settle(
        run,
        start,
        [act(PLAYER_ACTOR, `spell:${spell(slug)}|@${String(aim)},0`)],
        LOW,
      );
      expect(damageOf(cast.events, "a")).toHaveLength(1);
      expect(zonesOf(cast.state).map((item) => item.zone)).toEqual(zone);
      const onA: DndState = {
        ...cast.state,
        combat: start.combat && { ...start.combat, index: 1 },
      };
      expect(
        damageOf(settle(run, onA, [endTurn], LOW).events, "a"),
      ).toHaveLength(1);
    },
  );

  const onGrid = (...placed: readonly [Actor, number, number][]): DndState => {
    const state = fight(
      ...placed.map(([item, x, y]) => ({ ...item, position: { x, y } })),
    );
    return state.combat
      ? {
          ...state,
          combat: { ...state.combat, grid: { width: 14, height: 14 } },
        }
      : state;
  };
  const turnOf = (state: DndState, index: number): DndState =>
    state.combat ? { ...state, combat: { ...state.combat, index } } : state;
  const restrained = (state: DndState, id: string): boolean =>
    hasCondition(actor(state, id), "restrained");

  it("drifts Cloudkill away from its caster as the caster's turn starts, and moves Moonbeam with an action", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["cloudkill", "moonbeam"], level: 9 }), 0, 0],
      [monster("a"), 12, 0],
    );
    const cloud = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("cloudkill")}|@6,0`)],
      LOW,
    );
    expect(damageOf(cloud.events, "a")).toEqual([]);
    const drifted = settle(run, turnOf(cloud.state, 1), [endTurn], LOW);
    expect(zonesOf(drifted.state)[0]?.at).toEqual({ x: 8, y: 0 });
    expect(damageOf(drifted.events, "a")).toEqual([5]);
    const beam = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("moonbeam")}|@3,3`)],
      LOW,
    );
    const mine = turnOf(
      {
        ...beam.state,
        actors: {
          ...beam.state.actors,
          [PLAYER_ACTOR]: {
            ...actor(beam.state, PLAYER_ACTOR),
            budget: { action: true, bonusAction: true, reaction: true },
          },
        },
      },
      0,
    );
    const moved = settle(
      run,
      mine,
      [act(PLAYER_ACTOR, `zone-move:spell:${spell("moonbeam")}|@11,0`)],
      LOW,
    );
    expect(zonesOf(moved.state)[0]?.at).toEqual({ x: 11, y: 0 });
    expect(damageOf(moved.events, "a")).toEqual([2]);
  });

  it("holds one creature at a time in Conjure Elemental, and hurts or frees it as its turns start", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["conjure-elemental"], level: 9 }), 0, 0],
      [monster("a"), 5, 5],
      [monster("b"), 6, 5],
    );
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("conjure-elemental")}|@5,5`), endTurn],
      LOW,
    );
    // The caster ends its turn, and the spirit seizes the first foe as its turn starts.
    expect(restrained(cast.state, "a")).toBe(true);
    expect(damageOf(cast.events, "a")).toEqual([8]);
    const second = settle(run, cast.state, [endTurn], LOW);
    expect(restrained(second.state, "b")).toBe(false);
    expect(damageOf(second.events, "b")).toEqual([]);
    const back = turnOf(second.state, 0);
    const hurt = settle(run, back, [endTurn], LOW);
    expect(damageOf(hurt.events, "a")).toEqual([4]);
    expect(restrained(settle(run, back, [endTurn], HIGH).state, "a")).toBe(
      false,
    );
  });

  it("asks Conjure Elemental's caster for its element, and its area deals that", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["conjure-elemental"], level: 9 }), 0, 0],
      [monster("a"), 5, 5],
    );
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("conjure-elemental")}|@5,5`)],
      LOW,
      (decision) =>
        decision.id.startsWith(`${NS}:zoneType:`)
          ? "cold"
          : (decision.options[0]?.id ?? ""),
    );
    const asked = cast.decisions.find(({ id }) =>
      id.startsWith(`${NS}:zoneType:`),
    );
    expect(asked?.options.map(({ id }) => id)).toEqual([
      "lightning",
      "thunder",
      "fire",
      "cold",
    ]);
    const area = zonesOf(cast.state)[0]?.area;
    expect(area?.holding?.damage.map(({ type }) => type)).toEqual(["cold"]);
  });

  it("lets a foe shut in by Wall of Stone save to get out first", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["wall-of-stone"], level: 9 }), 0, 0],
      [monster("a"), 6, 6],
    );
    const wall = (dice: Dice) =>
      settle(
        run,
        start,
        [act(PLAYER_ACTOR, `spell:${spell("wall-of-stone")}|@6,6`)],
        dice,
      ).state;
    expect(actor(wall(LOW), "a").position).toEqual({ x: 6, y: 6 });
    expect(actor(wall(HIGH), "a").position).not.toEqual({ x: 6, y: 6 });
  });

  it("rolls a Resilient Sphere at half Speed, and lets a Forcecage's prisoner try to teleport out", async () => {
    const plain = await base();
    const printed = plain.content(
      "srd52:spell/misty-step",
    ) as unknown as Record<string, unknown>;
    const run = arenaRun(plain, {
      "srd52:spell/misty-step": {
        ...printed,
        automation: "full",
        activation: {
          cost: ["bonusAction", "slot"],
          targeting: { self: true },
          resolution: {
            kind: "automatic",
            damage: [],
            effects: [{ kind: "teleport", feet: 30 }],
          },
        },
      },
    });
    const seal = (modifier: Record<string, unknown>) => ({
      sourceId: "spell:test",
      casterId: "a",
      ends: "spellDuration" as const,
      modifier: { kind: "sealed" as const, ...modifier },
    });
    const me = hero(run, { spells: ["misty-step"], level: 5 });
    const rolling = { ...me, activeEffects: [seal({ rolls: true })] };
    expect(walkSpeed(rolling, deriveStats(rolling, run))).toBe(15);
    const caged = onGrid(
      [{ ...me, activeEffects: [seal({ teleportSave: "cha" })] }, 0, 0],
      [hero(run, { id: "friend" }), 3, 3],
      [monster("a"), 9, 9],
    );
    const step = act(
      PLAYER_ACTOR,
      `spell:${spell("misty-step")}|${PLAYER_ACTOR}`,
    );
    const stuck = settle(run, caged, [step], LOW).state;
    expect(actor(stuck, PLAYER_ACTOR).activeEffects).toHaveLength(1);
    expect(actor(stuck, PLAYER_ACTOR).resourcesSpent["slot:2"]).toBe(1);
    const out = settle(run, caged, [step], HIGH).state;
    expect(actor(out, PLAYER_ACTOR).activeEffects).toEqual([]);
    // So may one in a Forcecage's cage.
    const barred = onGrid(
      [
        {
          ...me,
          activeEffects: [
            {
              ...seal({}),
              modifier: {
                kind: "caged" as const,
                teleportSave: "cha" as const,
              },
            },
          ],
        },
        0,
        0,
      ],
      [monster("a"), 9, 9],
    );
    expect(
      actor(settle(run, barred, [step], LOW).state, PLAYER_ACTOR).activeEffects,
    ).toHaveLength(1);
    expect(
      actor(settle(run, barred, [step], HIGH).state, PLAYER_ACTOR)
        .activeEffects,
    ).toEqual([]);
  });

  it("rings Wall of Fire with fire that hides what's inside but can be walked into", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["wall-of-fire"], level: 7 }), 0, 0],
      [monster("a"), 7, 5],
      [monster("b"), 5, 5],
      [hero(run, { id: "friend" }), 5, 7],
    );
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("wall-of-fire")}|@5,5`)],
      LOW,
    );
    // The foe standing in the ring stays there, in the fire, and the ring blocks sight alone.
    expect(actor(cast.state, "a").position).toEqual({ x: 7, y: 5 });
    expect(blockedSquares(cast.state, "sight")).toContain("3,5");
    expect(blockedSquares(cast.state, "walking")).not.toContain("3,5");
    expect(
      coverFor(cast.state, { x: 0, y: 5 }, actor(cast.state, "b"), []),
    ).toBe("total");
    // One standing in the fire is seen and fought from either side of it, and sees out both ways.
    const burning = actor(cast.state, "a");
    expect(coverFor(cast.state, { x: 8, y: 5 }, burning, [])).not.toBe("total");
    expect(
      coverFor(cast.state, burning.position, actor(cast.state, "b"), ["a"]),
    ).not.toBe("total");
    const seen = partySight(cast.state, run).squares;
    expect(seen.has("5,6")).toBe(true);
    expect(seen.has("5,8")).toBe(true);
  });

  const layerMove = (state: DndState, id: string, to: string): Frame => ({
    kind: `${NS}:move`,
    payload: { actor: id, answer: to },
  });

  it("blinds a foe that starts its turn near a Prismatic Wall, and puts one walking through it through every layer", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["prismatic-wall"], level: 17 }), 6, 6],
      [monster("a"), 10, 6],
      [hero(run, { id: "friend" }), 2, 6],
    );
    const cast = settle(
      run,
      start,
      [act(PLAYER_ACTOR, `spell:${spell("prismatic-wall")}|@6,6`), endTurn],
      LOW,
    );
    expect(blockedSquares(cast.state, "sight")).toContain("9,6");
    expect(blockedSquares(cast.state, "walking")).not.toContain("9,6");
    expect(hasCondition(actor(cast.state, "a"), "blinded")).toBe(true);
    const fresh = turnOf(cast.state, 1);
    // Failing every save: the five colours' damage, then Indigo's Restrained stops it in the wall, and Violet blinds it.
    const failed = settle(run, fresh, [layerMove(fresh, "a", "8,6")], LOW);
    expect(damageOf(failed.events, "a")).toEqual([12, 12, 12, 12, 12]);
    expect(
      distanceFeet(actor(failed.state, "a").position, { x: 6, y: 6 }),
    ).toBe(15);
    expect(restrained(failed.state, "a")).toBe(true);
    const effects = actor(failed.state, "a").activeEffects;
    expect(
      effects.find(
        ({ modifier }) =>
          modifier.kind === "condition" && modifier.condition === "restrained",
      )?.secondFailure,
    ).toMatchObject({ condition: "petrified", count: 3 });
    expect(effects.some(({ banish }) => banish?.ability === "wis")).toBe(true);
    // Making every save: half damage, nothing else, and it walks on through.
    const saved = settle(run, fresh, [layerMove(fresh, "a", "8,6")], HIGH);
    expect(damageOf(saved.events, "a")).toEqual([36, 36, 36, 36, 36]);
    expect(actor(saved.state, "a").position).toEqual({ x: 8, y: 6 });
    expect(restrained(saved.state, "a")).toBe(false);
    // The caster's friends pass through unharmed.
    const friendly = turnOf(cast.state, 2);
    const crossed = settle(
      run,
      friendly,
      [layerMove(friendly, "friend", "4,6")],
      LOW,
    );
    expect(damageOf(crossed.events, "friend")).toEqual([]);
    expect(actor(crossed.state, "friend").position).toEqual({ x: 4, y: 6 });
    // A foe left to itself walks round the wall rather than through it.
    const context = contextOf(run, fresh, LOW);
    const step = stepToward(actor(fresh, "a"), context);
    expect(step === null || distanceFeet(step, { x: 6, y: 6 }) > 15).toBe(true);
  });

  it("asks Forcecage's caster for a cage or a box, and a cage stops walking out but not sight", async () => {
    const run = arenaRun(await base(), {});
    const start = onGrid(
      [hero(run, { spells: ["forcecage"], level: 13 }), 0, 6],
      [monster("a"), 6, 6],
    );
    const cast = (shape: string) =>
      settle(
        run,
        start,
        [act(PLAYER_ACTOR, `spell:${spell("forcecage")}|@6,6`)],
        LOW,
        (decision) =>
          decision.id.startsWith(`${NS}:shape:`)
            ? shape
            : (decision.options[0]?.id ?? ""),
      );
    const box = cast("Box");
    const asked = box.decisions.find(({ id }) => id.startsWith(`${NS}:shape:`));
    expect(asked?.options.map(({ id }) => id)).toEqual(["Box", "Cage"]);
    const given = (events: readonly SystemEvent[]) =>
      events.flatMap((event) =>
        event.kind === `${NS}:effectAdded` &&
        "payload" in event &&
        event.payload.actor === "a"
          ? [
              (event.payload.effect as Actor["activeEffects"][number]).modifier
                .kind,
            ]
          : [],
      );
    // A box shuts the foe away for longer than a stand-off, which ends the fight.
    expect(given(box.events)).toEqual(["sealed"]);
    const cage = cast("Cage");
    expect(given(cage.events)).toEqual(["caged"]);
    expect(blockedSquares(cage.state, "walking")).toContain("8,6");
    expect(blockedSquares(cage.state, "sight")).not.toContain("8,6");
    const caged = actor(cage.state, "a");
    expect(
      moveSquares(caged, cage.state, deriveStats(caged, run), run).every(
        ({ square }) => distanceFeet(square, { x: 6, y: 6 }) < 10,
      ),
    ).toBe(true);
    expect(
      coverFor(cage.state, { x: 0, y: 6 }, caged, [PLAYER_ACTOR]),
    ).not.toBe("total");
  });

  // Spirit Guardians is an area round its caster now (zones.ts), so nothing sits on the foes it caught.
  it("ends with the caster's Concentration, on everyone", async () => {
    const run = arenaRun(await base(), {});
    const at = (item: Actor, x: number): Actor => ({
      ...item,
      position: { x, y: 0 },
    });
    const start = fight(
      at(hero(run, { spells: ["spirit-guardians"] }), 0),
      at(monster("a"), 1),
      at(monster("b"), 2),
    );
    const cast = settle(
      run,
      {
        ...start,
        combat: start.combat
          ? { ...start.combat, grid: { width: 10, height: 10 } }
          : null,
      },
      [act(PLAYER_ACTOR, `spell:${spell("spirit-guardians")}|all`)],
      LOW,
    );
    expect(damageOf(cast.events)).toEqual([]);
    expect(actor(cast.state, "b").activeEffects).toEqual([]);
    expect(
      actor(cast.state, PLAYER_ACTOR).activeEffects.map(
        ({ modifier }) => modifier.kind,
      ),
    ).toEqual(["zone"]);
    const ended = applyDndEvent(
      cast.state,
      dndEvent(`${NS}:concentrationEnded`, { actor: PLAYER_ACTOR }),
    );
    expect(actor(ended, PLAYER_ACTOR).activeEffects).toEqual([]);
  });

  it("doesn't let the same spell from two casters hit twice in a turn", async () => {
    const run = arenaRun(await base(), {});
    const effect = {
      sourceId: `spell:${spell("moonbeam")}`,
      casterId: PLAYER_ACTOR,
      ends: "concentration" as const,
      modifier: {
        kind: "lingeringDamage" as const,
        when: "turnEnd" as const,
        damage: [{ amount: { dice: "2d10" }, type: "radiant" as const }],
        once: false,
      },
    };
    const target = {
      ...monster("a"),
      activeEffects: [effect, { ...effect, casterId: "ally" }],
    };
    const state = fight(target, hero(run), hero(run, { id: "ally" }));
    const tick = settle(run, state, [endTurn], LOW);
    expect(damageOf(tick.events, "a")).toEqual([2]);
  });

  it("runs Searing Smite at the start of the target's turn, and a save ends it", async () => {
    const run = arenaRun(await base(), {});
    const cast = settle(
      run,
      fight(hero(run, { spells: ["searing-smite"] }), monster("a")),
      [
        {
          kind: `${NS}:smite`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: "weapon:srd52:item/longsword",
            target: "a",
            critical: false,
            answer: `spell:${spell("searing-smite")}|a`,
          },
        },
      ],
      LOW,
    );
    expect(damageOf(cast.events, "a")).toEqual([1]);

    const failed = settle(run, cast.state, [endTurn], LOW);
    expect(failed.state.combat?.index).toBe(1);
    expect(damageOf(failed.events, "a")).toEqual([1]);
    expect(actor(failed.state, "a").activeEffects).toHaveLength(1);

    const passed = settle(run, cast.state, [endTurn], HIGH);
    expect(damageOf(passed.events, "a")).toEqual([6]);
    expect(actor(passed.state, "a").activeEffects).toEqual([]);
  });

  it("skips the turn of a monster it kills at the start of that turn", async () => {
    const run = arenaRun(await base(), {});
    const burning = {
      ...monster("a", "srd52:monster/dummy", 1),
      activeEffects: [
        {
          sourceId: "spell:x",
          casterId: PLAYER_ACTOR,
          ends: "spellDuration" as const,
          modifier: {
            kind: "lingeringDamage" as const,
            when: "turnStart" as const,
            damage: [{ amount: { dice: "1d6" }, type: "fire" as const }],
            once: false,
          },
        },
      ],
    };
    const state = fight(hero(run), burning, monster("b"));
    const after = settle(run, state, [endTurn], LOW);
    expect(kinds(after.events)).toContain("actorDefeated");
    expect(after.state.combat?.index).toBe(2);
    expect(nextDndDecision(after.state, run)?.actor).toBe("b");
  });

  it("ends the fight when it kills the last enemy", async () => {
    const run = arenaRun(await base(), {});
    const burning = {
      ...monster("a", "srd52:monster/dummy", 1),
      activeEffects: [
        {
          sourceId: "spell:x",
          casterId: PLAYER_ACTOR,
          ends: "spellDuration" as const,
          modifier: {
            kind: "lingeringDamage" as const,
            when: "turnEnd" as const,
            damage: [{ amount: { dice: "1d6" }, type: "fire" as const }],
            once: false,
          },
        },
      ],
    };
    const after = settle(run, fight(burning, hero(run)), [endTurn], LOW);
    expect(after.state.combat).toBeNull();
  });

  it("fires Acid Arrow's later damage once", async () => {
    const run = arenaRun(await base(), {});
    const hit = settle(
      run,
      fight(hero(run, { spells: ["acid-arrow"] }), monster("a")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: `spell:${spell("acid-arrow")}`,
            target: "a",
            critical: false,
            hadAdvantage: false,
            total: 30,
            natural: 15,
          },
        },
      ],
      LOW,
    );
    expect(damageOf(hit.events, "a")).toEqual([4]);
    const onA: DndState = {
      ...hit.state,
      combat: hit.state.combat && { ...hit.state.combat, index: 1 },
    };
    const tick = settle(run, onA, [endTurn], LOW);
    expect(damageOf(tick.events, "a")).toEqual([2]);
    expect(actor(tick.state, "a").activeEffects).toEqual([]);
  });
});

describe("several projectiles", () => {
  const missile = `spell:${spell("magic-missile")}`;

  it("offers each target and the lowest-HP choice", async () => {
    const run = arenaRun(await base(), {});
    const decision = nextDndDecision(
      fight(
        hero(run, { spells: ["magic-missile"] }),
        monster("a"),
        monster("b"),
      ),
      run,
    );
    const ids = decision?.options.map((option) => option.id) ?? [];
    expect(ids).toContain(`${missile}|a`);
    expect(ids).toContain(`${missile}|b`);
    expect(ids).toContain(`${missile}|all`);
  });

  it("lands every dart separately at 1d4 + 1", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["magic-missile"] }), monster("a"));
    const cast = settle(run, state, [act(PLAYER_ACTOR, `${missile}|a`)], LOW);
    expect(damageOf(cast.events, "a")).toEqual([2, 2, 2]);
  });

  it("sends darts at the lowest HP, moving on when it falls", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["magic-missile"] }),
      monster("big"),
      monster("small", "srd52:monster/dummy", 3),
    );
    const cast = settle(run, state, [act(PLAYER_ACTOR, `${missile}|all`)], LOW);
    expect(damageOf(cast.events, "small")).toEqual([2, 2]);
    expect(damageOf(cast.events, "big")).toEqual([2]);
    expect(
      kinds(cast.events).filter((kind) => kind === "actorDefeated"),
    ).toHaveLength(1);
  });

  it("adds a dart per slot level above 1, and spends that slot", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["magic-missile"] }), monster("a"));
    const cast = settle(run, state, [act(PLAYER_ACTOR, `${missile}|a|3`)], LOW);
    expect(damageOf(cast.events, "a")).toHaveLength(5);
    expect(actor(cast.state, PLAYER_ACTOR).resourcesSpent).toEqual({
      "slot:3": 1,
    });
  });

  it("makes a separate attack for each Scorching Ray", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["scorching-ray"] }), monster("a"));
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("scorching-ray")}|a`)],
      HIGH,
    );
    expect(
      kinds(cast.events).filter((kind) => kind === `${NS}:rollReported`),
    ).toHaveLength(3);
    expect(damageOf(cast.events, "a")).toEqual([24, 24, 24]); // critical hits, 4d6 each
  });

  it("gives Eldritch Blast more beams with character level", async () => {
    const run = arenaRun(await base(), {});
    const beams = (level: number): number => {
      const state = fight(
        hero(run, { spells: ["eldritch-blast"], level }),
        monster("a"),
      );
      const cast = settle(
        run,
        state,
        [act(PLAYER_ACTOR, `spell:${spell("eldritch-blast")}|a`)],
        HIGH,
      );
      return damageOf(cast.events, "a").length;
    };
    expect([1, 4, 5, 10, 11, 16, 17].map(beams)).toEqual([1, 1, 2, 2, 3, 3, 4]);
  });
});

describe("choosing targets and aiming areas", () => {
  const at = (who: Actor, x: number, y: number): Actor => ({
    ...who,
    position: { x, y },
  });
  const onGrid = (...actors: readonly Actor[]): DndState => {
    const state = fight(...actors);
    if (!state.combat) throw new Error("No fight");
    return {
      ...state,
      combat: { ...state.combat, grid: { width: 12, height: 12 } },
    };
  };
  // Answers each follow-up in turn from a list, as a player clicking would.
  const answers =
    (...list: string[]) =>
    (decision: Decision): string => {
      const next = list.shift();
      if (next === undefined)
        throw new Error(`Nothing left for ${decision.id}`);
      if (!decision.options.some((option) => option.id === next)) {
        throw new Error(`${next} isn't offered at ${decision.id}`);
      }
      return next;
    };
  const blessedIn = (events: readonly SystemEvent[]): string[] => [
    ...new Set(
      events.flatMap((event) =>
        event.kind === `${NS}:effectAdded` && "payload" in event
          ? [String(event.payload.actor)]
          : [],
      ),
    ),
  ];
  const bless = `spell:${spell("bless")}`;
  const missile = `spell:${spell("magic-missile")}`;
  const hold = `spell:${spell("hold-person")}`;
  const fireball = `spell:${spell("fireball")}`;

  it("builds turn option ids that parseOption takes apart and encodeOption puts back", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["bless", "magic-missile"] }),
      hero(run, { id: "b" }),
      monster("x"),
    );
    const ids =
      nextDndDecision(state, run)?.options.map((item) => item.id) ?? [];
    expect(ids).toContain(encodeOption(missile, "x"));
    expect(ids).toContain(encodeOption(missile, "x", 2));
    expect(ids).toContain(encodeOption(bless, "pick"));
    expect(ids).toContain(PASS);
    const known = new Set(
      deriveStats(actor(state, PLAYER_ACTOR), run).actions.map(
        (item) => item.id,
      ),
    );
    for (const id of ids) {
      const parts = parseOption(id);
      expect(encodeOption(...parts)).toBe(id);
      if (parts.length > 1) expect(known).toContain(parts[0]);
    }
  });

  it("lets Bless pick 2 of 3 allies, take one back, and cast", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["bless"] }),
      hero(run, { id: "b" }),
      hero(run, { id: "c" }),
      monster("x"),
    );
    const ids = nextDndDecision(state, run)?.options.map((item) => item.id);
    expect(ids).toContain(`${bless}|pick`);
    expect(ids).not.toContain(`${bless}|all`);
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${bless}|pick`)],
      LOW,
      answers("+b", "+c", "-c", `+${PLAYER_ACTOR}`, "cast"),
    );
    expect(blessedIn(cast.events).sort()).toEqual([PLAYER_ACTOR, "b"].sort());
    const last = cast.decisions.at(-1);
    expect(last?.options.find((item) => item.id === "cast")?.label).toBe(
      "Cast Bless (2 of 3)",
    );
    expect(actor(cast.state, PLAYER_ACTOR).resourcesSpent).toEqual({
      "slot:1": 1,
    });
  });

  it("spends nothing when the caster goes back", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["bless"] }), monster("x"));
    const backed = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${bless}|pick`)],
      LOW,
      answers(`+${PLAYER_ACTOR}`, "back"),
    );
    expect(backed.events).toEqual([]);
  });

  it("splits Magic Missile's darts, with repeats, and casts only once all are aimed", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["magic-missile"] }),
      monster("a"),
      monster("b"),
    );
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${missile}|pick`)],
      LOW,
      answers("+a", "+a", "+b", "cast"),
    );
    expect(
      cast.decisions
        .slice(0, 3)
        .some((item) => item.options.some((o) => o.id === "cast")),
    ).toBe(false);
    expect(damageOf(cast.events, "a")).toEqual([2, 2]);
    expect(damageOf(cast.events, "b")).toEqual([2]);
  });

  it("aims Eldritch Blast's beams at different foes once it has two", async () => {
    const run = arenaRun(await base(), {});
    const blast = `spell:${spell("eldritch-blast")}`;
    const state = fight(
      hero(run, { spells: ["eldritch-blast"], level: 5 }),
      monster("a"),
      monster("b"),
    );
    const ids = nextDndDecision(state, run)?.options.map((item) => item.id);
    expect(ids).toContain(`${blast}|pick`);
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${blast}|pick`)],
      HIGH,
      answers("+a", "+b", "cast"),
    );
    expect(damageOf(cast.events, "a")).toHaveLength(1);
    expect(damageOf(cast.events, "b")).toHaveLength(1);
  });

  it("lets Hold Person cast at level 3 pick two creatures", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["hold-person"], level: 3 }),
      monster("a", PERSON),
      monster("b", PERSON),
      monster("c", PERSON),
    );
    const ids = nextDndDecision(state, run)?.options.map((item) => item.id);
    expect(ids).toContain(`${hold}|a`);
    expect(ids).toContain(`${hold}|pick|3`);
    expect(ids).not.toContain(`${hold}|a|3`);
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${hold}|pick|3`)],
      LOW,
      answers("+a", "+c", "cast"),
    );
    expect(hasCondition(actor(cast.state, "a"), "paralyzed")).toBe(true);
    expect(hasCondition(actor(cast.state, "b"), "paralyzed")).toBe(false);
    expect(hasCondition(actor(cast.state, "c"), "paralyzed")).toBe(true);
  });

  it("aims Fireball at an empty square, and burns an ally and the caster caught in it", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      at(hero(run, { spells: ["fireball"] }), 0, 0),
      at(hero(run, { id: "ally" }), 4, 4),
      at(monster("a"), 8, 8),
      at(monster("b"), 11, 11),
    );
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${fireball}|aim`)],
      LOW,
      answers("8,4"),
    );
    const [aim] = cast.decisions;
    expect(aim?.options.find((o) => o.id === "8,4")?.label).toBe(
      "I5: catches a, and also Hero",
    );
    expect(aim?.options.find((o) => o.id === "2,2")?.label).toBe(
      "C3: catches only your side: Hero and you",
    );
    // Best for the caster first: both foes and nobody of theirs.
    expect(aim?.options[0]?.label).toMatch(/: catches a and b$/);
    expect(damageOf(cast.events, "a")).toHaveLength(1);
    expect(damageOf(cast.events, "ally")).toHaveLength(1);
    expect(damageOf(cast.events, "b")).toEqual([]);
    expect(damageOf(cast.events, PLAYER_ACTOR)).toEqual([]);
  });

  it("aims Burning Hands in one of 8 directions", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      at(hero(run, { spells: ["burning-hands"] }), 5, 5),
      at(monster("a"), 6, 5),
      at(monster("b"), 7, 5),
      at(monster("c"), 5, 7),
    );
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("burning-hands")}|aim`)],
      LOW,
      answers("6,5"),
    );
    const labels = cast.decisions[0]?.options.map((o) => o.label) ?? [];
    expect(labels).toHaveLength(9);
    expect(labels).toContain("East: catches a and b");
    expect(labels).toContain("South: catches c");
    expect(damageOf(cast.events, "a")).toHaveLength(1);
    expect(damageOf(cast.events, "b")).toHaveLength(1);
    expect(damageOf(cast.events, "c")).toEqual([]);
  });

  it("has the AI aim clear of its allies, and skip an area that would mostly hurt its own side", async () => {
    const run = arenaRun(await base(), {});
    const policy = (state: DndState) => (decision: Decision) =>
      choosePolicy(decision, contextOf(run, state, LOW));
    const crowd = onGrid(
      at(hero(run, { spells: ["fireball"] }), 0, 0),
      at(hero(run, { id: "ally" }), 5, 5),
      at(monster("a"), 9, 9),
      at(monster("b"), 10, 10),
      at(monster("c"), 6, 6),
    );
    const aimed = settle(
      run,
      crowd,
      [act(PLAYER_ACTOR, `${fireball}|aim`)],
      LOW,
      policy(crowd),
    );
    expect(damageOf(aimed.events, "ally")).toEqual([]);
    expect(damageOf(aimed.events, "a")).toHaveLength(1);
    expect(damageOf(aimed.events, "b")).toHaveLength(1);

    // Every square that would catch this foe also catches an ally beside it.
    const close = onGrid(
      at(hero(run, { spells: ["fireball"] }), 0, 0),
      at(hero(run, { id: "left" }), 5, 6),
      at(monster("a"), 6, 6),
      at(hero(run, { id: "right" }), 7, 6),
    );
    const turn = nextDndDecision(close, run);
    if (!turn) throw new Error("No turn");
    expect(turn.options.map((o) => o.id)).toContain(`${fireball}|aim`);
    expect(choosePolicy(turn, contextOf(run, close, LOW))).not.toContain(
      fireball,
    );
  });

  it("has the AI bless its allies and pile darts on whoever they can drop", async () => {
    const run = arenaRun(await base(), {});
    const party = fight(
      hero(run, { spells: ["bless"] }),
      hero(run, { id: "b" }),
      monster("x"),
    );
    const blessed = settle(
      run,
      party,
      [act(PLAYER_ACTOR, `${bless}|pick`)],
      LOW,
      (decision) => choosePolicy(decision, contextOf(run, party, LOW)),
    );
    expect(blessedIn(blessed.events).sort()).toEqual(
      [PLAYER_ACTOR, "b"].sort(),
    );

    const foes = fight(
      hero(run, { spells: ["magic-missile"] }),
      monster("big"),
      monster("small", "srd52:monster/dummy", 3),
    );
    const darts = settle(
      run,
      foes,
      [act(PLAYER_ACTOR, `${missile}|pick`)],
      LOW,
      (decision) => choosePolicy(decision, contextOf(run, foes, LOW)),
    );
    expect(damageOf(darts.events, "small")).toEqual([2]);
    expect(damageOf(darts.events, "big")).toEqual([2, 2]);
  });

  it("replays a save with chosen targets and an aimed Fireball exactly", async () => {
    const plain = await base();
    const pregen = PregenSchema.parse(plain.content("srd52:pregen/wizard"));
    const [first] = pregen.build.levels;
    if (!first) throw new Error("The pregen has no levels");
    const run = arenaRun(plain, {
      "srd52:pregen/wizard": {
        ...pregen,
        build: {
          ...pregen.build,
          levels: [
            {
              ...first,
              answers: [
                ...first.answers,
                { kind: "spells", values: [spell("bless"), spell("fireball")] },
              ],
            },
          ],
        },
      },
    });
    const seed = "targets";
    let { state, pending } = startRun(run, seed);
    const inputs: Input[] = [{ kind: "start" }];
    const done = { bless: false, fireball: false, aimedAt: "" };
    for (let count = 0; pending && count < 400; count += 1) {
      const { id, options, actor: who } = pending;
      const has = (option: string) => options.some((o) => o.id === option);
      // Never flee: the road before the fight is a way out now, and this test stays in the fight.
      let chosen = options.find((o) => o.id !== "flee")?.id ?? "";
      if (has("srd52:pregen/wizard")) chosen = "srd52:pregen/wizard";
      else if (who === PLAYER_ACTOR && !done.bless && has(`${bless}|pick`)) {
        chosen = `${bless}|pick`;
      } else if (id.startsWith(`${NS}:targets:`)) {
        chosen = options.find((o) => o.id.startsWith("+"))?.id ?? "cast";
        if (chosen === "cast") done.bless = true;
      } else if (
        who === PLAYER_ACTOR &&
        !done.fireball &&
        has(`${fireball}|aim`)
      ) {
        chosen = `${fireball}|aim`;
      } else if (id.startsWith(`${NS}:aim:`)) {
        // Any square at all, not only one with a creature in it.
        chosen =
          options.find((o) => o.label.endsWith("catches nobody"))?.id ?? "";
        done.fireball = true;
        done.aimedAt = chosen;
      }
      const input: Input = { kind: "answer", decisionId: id, optionId: chosen };
      const outcome = step(run, state, input);
      if (!outcome.ok) throw new Error(outcome.error);
      ({ state, pending } = outcome);
      inputs.push(input);
      if (done.bless && done.fireball) break;
    }
    expect(done).toMatchObject({ bless: true, fireball: true });
    expect(done.aimedAt).toMatch(/^\d+,\d+$/);
    expect(replayInputs(run, seed, inputs).state).toStrictEqual(state);
  });
});

describe("extra damage riders", () => {
  const sword = "weapon:srd52:item/longsword";
  const hit = (
    attacker: string,
    actionId: string,
    target: string,
    critical = false,
  ) => ({
    attacker,
    actionId,
    target,
    critical,
    hadAdvantage: false,
    total: 30,
    natural: 15,
  });

  it("adds Hex's die only when its caster hits the cursed target, and doubles it on a critical", async () => {
    const run = arenaRun(await base(), {});
    const cast = settle(
      run,
      fight(
        hero(run, { spells: ["hex"] }),
        hero(run, { id: "ally" }),
        monster("a"),
        monster("b"),
      ),
      [act(PLAYER_ACTOR, `spell:${spell("hex")}|a`)],
      HIGH,
    );
    const damage = (
      attacker: string,
      target: string,
      critical = false,
    ): number[] =>
      damageOf(
        settle(
          run,
          cast.state,
          [
            {
              kind: `${NS}:applyHit`,
              payload: hit(attacker, sword, target, critical),
            },
          ],
          HIGH,
        ).events,
      );
    expect(damage(PLAYER_ACTOR, "a")).toEqual([9, 6]);
    expect(damage(PLAYER_ACTOR, "a", true)).toEqual([19, 12]);
    expect(damage(PLAYER_ACTOR, "b")).toEqual([9]);
    expect(damage("ally", "a")).toEqual([9]);
  });

  it("adds Conjure Minor Elementals' damage only to hits in its Emanation, and more with a higher slot", async () => {
    const run = arenaRun(await base(), {});
    const cme = `spell:${spell("conjure-minor-elementals")}`;
    const at = (item: Actor, x: number): Actor => ({
      ...item,
      position: { x, y: 0 },
    });
    const placed = fight(
      at(hero(run, { spells: ["conjure-minor-elementals"], level: 9 }), 0),
      at(monster("a"), 1),
      at(monster("b"), 6),
    );
    const start: DndState = placed.combat
      ? {
          ...placed,
          combat: { ...placed.combat, grid: { width: 10, height: 10 } },
        }
      : placed;
    const damage = (slot: string, target: string): number[] => {
      const cast = settle(
        run,
        start,
        [act(PLAYER_ACTOR, `${cme}|${PLAYER_ACTOR}|${slot}`)],
        HIGH,
      );
      return damageOf(
        settle(
          run,
          cast.state,
          [
            {
              kind: `${NS}:applyHit`,
              payload: hit(PLAYER_ACTOR, sword, target),
            },
          ],
          HIGH,
        ).events,
      );
    };
    expect(damage("4", "a")).toEqual([9, 16]);
    expect(damage("5", "a")).toEqual([9, 24]);
    expect(damage("4", "b")).toEqual([9]);
  });

  it("limits Divine Favor to weapons, and counts it once", async () => {
    const run = arenaRun(await base(), {});
    const favor = `spell:${spell("divine-favor")}`;
    const cast = settle(
      run,
      fight(hero(run, { spells: ["divine-favor", "fire-bolt"] }), monster("a")),
      [act(PLAYER_ACTOR, `${favor}|${PLAYER_ACTOR}`)],
      HIGH,
    );
    const twice = settle(
      run,
      cast.state,
      [act(PLAYER_ACTOR, `${favor}|${PLAYER_ACTOR}`)],
      HIGH,
    );
    const damage = (actionId: string): number[] =>
      damageOf(
        settle(
          run,
          twice.state,
          [
            {
              kind: `${NS}:applyHit`,
              payload: hit(PLAYER_ACTOR, actionId, "a"),
            },
          ],
          HIGH,
        ).events,
      );
    expect(damage(sword)).toEqual([9, 4]);
    expect(damage(`spell:${spell("fire-bolt")}`)).toEqual([10]);
  });

  it("offers a smite after a melee weapon hit, doubled on a critical", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["divine-smite"] }), monster("a"));
    const smited = settle(
      run,
      state,
      [
        {
          kind: `${NS}:applyHit`,
          payload: hit(PLAYER_ACTOR, sword, "a", true),
        },
      ],
      HIGH,
    );
    expect(smited.decisions[0]?.id).toContain(":afterHit:");
    expect(damageOf(smited.events, "a")).toEqual([19, 32]); // 4d8 at the highest roll
    const after = actor(smited.state, PLAYER_ACTOR);
    expect(after.budget.bonusAction).toBe(false);
    expect(after.resourcesSpent).toEqual({ "slot:1": 1 });
  });

  it("lets a smite be upcast or declined", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["divine-smite"] }), monster("a"));
    const frames: Frame[] = [
      { kind: `${NS}:applyHit`, payload: hit(PLAYER_ACTOR, sword, "a") },
    ];
    const upcast = settle(run, state, frames, HIGH, (decision) => {
      const option = decision.options.find((item) => item.id.endsWith("|3"));
      return option?.id ?? "";
    });
    expect(damageOf(upcast.events, "a")).toEqual([9, 32]);
    expect(actor(upcast.state, PLAYER_ACTOR).resourcesSpent).toEqual({
      "slot:3": 1,
    });
    const declined = settle(run, state, frames, HIGH, () => "decline");
    expect(damageOf(declined.events, "a")).toEqual([9]);
    expect(actor(declined.state, PLAYER_ACTOR).resourcesSpent).toEqual({});
  });

  it("doesn't offer a melee smite on a ranged hit, nor without a Bonus Action, nor to a target already down", async () => {
    const run = arenaRun(await base(), {});
    const ranged = hero(run, {
      spells: ["divine-smite"],
      inventory: ["srd52:item/shortbow"],
    });
    const shot = settle(
      run,
      fight(ranged, monster("a")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: hit(PLAYER_ACTOR, "weapon:srd52:item/shortbow", "a"),
        },
      ],
      HIGH,
    );
    expect(shot.decisions).toEqual([]);

    const spent = hero(run, { spells: ["divine-smite"] });
    const tired = settle(
      run,
      fight(
        { ...spent, budget: { ...spent.budget, bonusAction: false } },
        monster("a"),
      ),
      [{ kind: `${NS}:applyHit`, payload: hit(PLAYER_ACTOR, sword, "a") }],
      HIGH,
    );
    expect(tired.decisions).toEqual([]);

    const killed = settle(
      run,
      fight(spent, monster("a", "srd52:monster/dummy", 1), monster("b")),
      [{ kind: `${NS}:applyHit`, payload: hit(PLAYER_ACTOR, sword, "a") }],
      HIGH,
    );
    expect(killed.decisions).toEqual([]);
  });

  it("never treats a smite as a reaction to being hit", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(monster("a"), hero(run, { spells: ["divine-smite"] }));
    const rolled = runAttackRoll(
      { attacker: "a", actionId: "monster:0", target: PLAYER_ACTOR },
      contextOf(run, state, { below: () => 0, roll: () => 15 }),
    );
    expect(rolled.frames?.[0]?.kind).toBe(`${NS}:applyHit`);
  });
});

describe("scaling by level and slot", () => {
  it("grows a cantrip's dice at character levels 5, 11 and 17", async () => {
    const run = arenaRun(await base(), {});
    const dice = [1, 4, 5, 10, 11, 16, 17, 20].map((level) => {
      const action = deriveStats(
        hero(run, { spells: ["fire-bolt"], level }),
        run,
      ).actions.find((item) => item.id === `spell:${spell("fire-bolt")}`);
      const resolution = action?.activation.resolution;
      return resolution?.kind === "attack"
        ? resolution.damage[0]?.amount.dice
        : undefined;
    });
    expect(dice).toEqual([
      "1d10",
      "1d10",
      "2d10",
      "2d10",
      "3d10",
      "3d10",
      "4d10",
      "4d10",
    ]);
  });

  it("casts Fireball higher for more dice, and spends the slot chosen", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["fireball"] }), monster("a"));
    const decision = nextDndDecision(state, run);
    expect(decision?.options.map((option) => option.id)).toContain(
      `spell:${spell("fireball")}|all|5`,
    );
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("fireball")}|all|5`)],
      LOW,
    );
    expect(damageOf(cast.events, "a")).toEqual([10]);
    expect(actor(cast.state, PLAYER_ACTOR).resourcesSpent).toEqual({
      "slot:5": 1,
    });
  });

  it("offers no higher slot when the spell wouldn't gain from one", async () => {
    const run = arenaRun(await base(), {});
    const decision = nextDndDecision(
      fight(hero(run, { spells: ["shield-of-faith"] }), monster("a")),
      run,
    );
    const ids = decision?.options.map((option) => option.id) ?? [];
    expect(ids.filter((id) => id.includes("shield-of-faith"))).toHaveLength(1);
  });

  it("uses a higher slot when the lower ones are gone", async () => {
    const run = arenaRun(await base(), {});
    const out = {
      ...hero(run, { spells: ["magic-missile"] }),
      resourcesSpent: { "slot:1": 4 },
    };
    const cast = settle(
      run,
      fight(out, monster("a")),
      [act(PLAYER_ACTOR, `spell:${spell("magic-missile")}|a`)],
      LOW,
    );
    expect(damageOf(cast.events, "a")).toHaveLength(4);
    expect(actor(cast.state, PLAYER_ACTOR).resourcesSpent).toEqual({
      "slot:1": 4,
      "slot:2": 1,
    });
  });

  it("adds the extra targets of a higher slot after the one chosen", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["hold-person"] }),
      monster("a", PERSON),
      monster("b", PERSON),
      monster("c", PERSON, 400),
    );
    const cast = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("hold-person")}|a|3`)],
      LOW,
    );
    expect(actor(cast.state, "a").activeEffects).toHaveLength(1);
    expect(actor(cast.state, "c").activeEffects).toHaveLength(1);
    expect(actor(cast.state, "b").activeEffects).toHaveLength(0);
  });

  it("adds dice only to amounts that use the same die", () => {
    const activation = scaleActivation(
      {
        cost: ["action"],
        targeting: { self: true },
        resolution: {
          kind: "automatic",
          damage: [
            { amount: { dice: "2d10" }, type: "bludgeoning" },
            { amount: { dice: "4d6" }, type: "cold" },
          ],
          effects: [],
        },
      },
      { addDice: "1d10" },
      2,
    );
    expect(
      activation.resolution.kind === "automatic" &&
        activation.resolution.damage.map((item) => item.amount.dice),
    ).toEqual(["4d10", "4d6"]);
  });
});

describe("monster traits", () => {
  const trait = (kind: string, fields = {}) => ({
    "srd52:monster/wolf": dummy("srd52:monster/wolf", {
      passives: [{ kind }],
      ...fields,
    }),
  });
  const WOLF = "srd52:monster/wolf";

  it("has a creature with no automated actions pass its turn", async () => {
    const run = arenaRun(await base(), {
      [WOLF]: dummy(WOLF, { actions: [] }),
    });
    const state = fight(monster("w", WOLF), hero(run));
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("The creature has no turn");
    expect(decision.options.map((option) => option.id)).toEqual(["pass"]);
    expect(
      choosePolicy(
        decision,
        contextOf(run, state, createDice(rngFromSeed("pass"))),
      ),
    ).toBe("pass");
  });

  it("gives Pack Tactics Advantage only with an ally able to act", async () => {
    const run = arenaRun(await base(), trait("packTactics"));
    const rolls = (state: DndState): number => {
      const { dice, d20s } = countingD20s(LOW);
      runAttackRoll(
        { attacker: "w", actionId: "monster:0", target: PLAYER_ACTOR },
        contextOf(run, state, dice),
      );
      return d20s();
    };
    const wolf = monster("w", WOLF);
    expect(rolls(fight(wolf, hero(run)))).toBe(1);
    expect(rolls(fight(wolf, monster("friend"), hero(run)))).toBe(2);
    expect(rolls(fight(wolf, monster("fallen", WOLF, 0), hero(run)))).toBe(1);
  });

  it("lets Undead Fortitude keep a monster at 1 HP on a passed save", async () => {
    const run = arenaRun(await base(), trait("undeadFortitude"));
    const weak = monster("z", WOLF, 5);
    const finish = (dice: Dice, critical = false) =>
      settle(
        run,
        fight(hero(run), weak, monster("other")),
        [
          {
            kind: `${NS}:applyHit`,
            payload: {
              attacker: PLAYER_ACTOR,
              actionId: "weapon:srd52:item/longsword",
              target: "z",
              critical,
              hadAdvantage: false,
              total: 30,
              natural: 15,
            },
          },
        ],
        dice,
      );
    // The d8 and the save die both roll high here, and a natural 20 on the Constitution save beats DC 12.
    const survived = finish(HIGH);
    expect(actor(survived.state, "z").hp).toBe(1);
    expect(kinds(survived.events)).not.toContain("actorDefeated");
    // On a Critical Hit there's no save.
    const crit = finish(HIGH, true);
    expect(actor(crit.state, "z").hp).toBe(0);
    expect(kinds(crit.events)).toContain("actorDefeated");
  });

  it("gives Undead Fortitude no save against Radiant damage, or on a failed roll", async () => {
    const run = arenaRun(await base(), trait("undeadFortitude"));
    const weak = monster("z", WOLF, 2);
    const cast = settle(
      run,
      fight(hero(run, { spells: ["guiding-bolt"] }), weak, monster("other")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: `spell:${spell("guiding-bolt")}`,
            target: "z",
            critical: false,
            hadAdvantage: false,
            total: 30,
            natural: 15,
          },
        },
      ],
      HIGH,
    );
    expect(actor(cast.state, "z").hp).toBe(0);
    const failed = settle(
      run,
      fight(hero(run, { spells: ["magic-missile"] }), weak, monster("other")),
      [act(PLAYER_ACTOR, `spell:${spell("magic-missile")}|z`)],
      LOW,
    );
    expect(actor(failed.state, "z").hp).toBe(0);
  });

  it("gives Magic Resistance Advantage on saves against spells only", async () => {
    const breath = {
      name: "Breath",
      activation: {
        cost: ["action"],
        targeting: { creatures: 1, range: 15, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "dex",
          dc: { base: 10 },
          damage: [{ amount: { dice: "1d6" }, type: "fire" }],
        },
      },
    };
    const run = arenaRun(await base(), {
      ...trait("magicResistance"),
      "srd52:monster/dragon": dummy("srd52:monster/dragon", {
        actions: [breath],
      }),
    });
    const d20sFor = (attacker: Actor, answer: string): number => {
      const { dice, d20s } = countingD20s(LOW);
      runTakeAction(
        { actor: attacker.id, answer },
        contextOf(run, fight(attacker, monster("w", WOLF)), dice),
      );
      return d20s();
    };
    expect(
      d20sFor(
        hero(run, { spells: ["sacred-flame"] }),
        `spell:${spell("sacred-flame")}|w`,
      ),
    ).toBe(2);
    const dragon = {
      ...monster("d", "srd52:monster/dragon"),
      side: "party" as const,
    };
    expect(d20sFor(dragon, "monster:0|w")).toBe(1);
  });

  it("keeps a condition off a creature immune to it", async () => {
    const shove = {
      name: "Shove",
      activation: {
        cost: ["action"],
        targeting: { creatures: 1, range: 5, side: "enemy" },
        resolution: {
          kind: "attack",
          attack: { type: "weapon", flatBonus: 4 },
          damage: [{ amount: { dice: "1d4" }, type: "bludgeoning" }],
          onHit: [
            {
              kind: "applyCondition",
              condition: "prone",
              duration: { minutes: 1 },
            },
          ],
        },
      },
    };
    const run = arenaRun(await base(), {
      ...trait("conditionImmunity", {
        passives: [{ kind: "conditionImmunity", condition: "prone" }],
      }),
      "srd52:monster/bully": dummy("srd52:monster/bully", {
        actions: [shove],
      }),
    });
    const bully = {
      ...monster("b", "srd52:monster/bully"),
      side: "party" as const,
    };
    const hit = (target: Actor) =>
      settle(
        run,
        fight(bully, target, hero(run)),
        [
          {
            kind: `${NS}:applyHit`,
            payload: {
              attacker: "b",
              actionId: "monster:0",
              target: target.id,
              critical: false,
              hadAdvantage: false,
              total: 30,
              natural: 15,
            },
          },
        ],
        LOW,
      );
    expect(
      hasCondition(actor(hit(monster("w", WOLF)).state, "w"), "prone"),
    ).toBe(false);
    expect(hasCondition(actor(hit(monster("o")).state, "o"), "prone")).toBe(
      true,
    );
  });

  it("has Regeneration heal at the start of the creature's turn, up to its maximum", async () => {
    const run = arenaRun(
      await base(),
      trait("regeneration", {
        passives: [{ kind: "regeneration", hp: 15, stoppedBy: ["fire"] }],
      }),
    );
    const turn = (hp: number) =>
      actor(
        settle(run, fight(hero(run), monster("t", WOLF, hp)), [endTurn], LOW)
          .state,
        "t",
      ).hp;
    expect(turn(400)).toBe(415);
    expect(turn(495)).toBe(500);
  });
});

describe("monster Multiattack routines and area choices", () => {
  const attackAction = (name: string) => ({
    name,
    activation: {
      cost: ["action"],
      targeting: { creatures: 1, range: 5, side: "enemy" },
      resolution: {
        kind: "attack",
        attack: { type: "weapon", flatBonus: 4 },
        damage: [{ amount: { dice: "1d6" }, type: "slashing" }],
      },
    },
  });
  const beast = (
    names: readonly string[],
    multiattack: number,
    sentence?: string,
  ) => ({
    "srd52:monster/beast": dummy("srd52:monster/beast", {
      actions: names.map(attackAction),
      multiattack,
      ...(sentence
        ? { text: `Actions Multiattack. ${sentence} Bite. Melee.` }
        : {}),
    }),
  });
  const routineOf = async (
    names: readonly string[],
    multiattack: number,
    sentence: string | undefined,
    chosen: number,
  ): Promise<readonly string[]> => {
    const run = arenaRun(await base(), beast(names, multiattack, sentence));
    const state = fight(monster("m", "srd52:monster/beast"), hero(run));
    const frames = runTakeAction(
      { actor: "m", answer: `monster:${String(chosen)}|${PLAYER_ACTOR}` },
      contextOf(run, state, LOW),
    ).frames;
    return (frames ?? []).flatMap((item) =>
      item.kind === `${NS}:attackRoll`
        ? [names[Number(String(item.payload.actionId).split(":")[1])] ?? ""]
        : [],
    );
  };

  it("makes the printed mix, whichever attack was chosen", async () => {
    const sentence = "The beast makes one Bite attack and two Thrash attacks.";
    const names = ["Bite", "Thrash"];
    expect(await routineOf(names, 3, sentence, 0)).toEqual([
      "Bite",
      "Thrash",
      "Thrash",
    ]);
    expect(await routineOf(names, 3, sentence, 1)).toEqual([
      "Bite",
      "Thrash",
      "Thrash",
    ]);
  });

  it("spreads a tarrasque's other attacks across the ones it names", async () => {
    const sentence =
      "The tarrasque makes one Bite attack and three other attacks, using Claw or Tail in any combination.";
    expect(await routineOf(["Bite", "Claw", "Tail"], 4, sentence, 0)).toEqual([
      "Bite",
      "Claw",
      "Tail",
      "Claw",
    ]);
  });

  it("repeats the chosen attack when the block allows any combination", async () => {
    const sentence =
      "The centaur makes two attacks, using Pike or Longbow in any combination.";
    const names = ["Pike", "Longbow"];
    expect(await routineOf(names, 2, sentence, 1)).toEqual([
      "Longbow",
      "Longbow",
    ]);
    const either = "The warrior makes two Pike or Longbow attacks.";
    expect(await routineOf(names, 2, either, 1)).toEqual([
      "Longbow",
      "Longbow",
    ]);
  });

  it("has the ranged copy of a Melee or Ranged attack follow the melee routine", async () => {
    const sentence = "The beast makes two Spear attacks.";
    const names = ["Spear", "Spear (ranged)"];
    expect(await routineOf(names, 2, sentence, 0)).toEqual(["Spear", "Spear"]);
    expect(await routineOf(names, 2, sentence, 1)).toEqual([
      "Spear (ranged)",
      "Spear (ranged)",
    ]);
  });

  it("keeps a printed choice of two routines apart", async () => {
    const sentence =
      "The devil makes one Claws attack and one Tail attack, or it makes two Hurl Flame attacks.";
    const names = ["Claws", "Tail", "Hurl Flame"];
    expect(await routineOf(names, 2, sentence, 1)).toEqual(["Claws", "Tail"]);
    expect(await routineOf(names, 2, sentence, 2)).toEqual([
      "Hurl Flame",
      "Hurl Flame",
    ]);
    expect(
      await routineOf(
        ["Maul", "Burst"],
        3,
        "The dao makes three Maul attacks or two Burst attacks.",
        1,
      ),
    ).toEqual(["Burst", "Burst"]);
  });

  it("makes an attack outside the routine only once, and the policy prefers the routine", async () => {
    const sentence = "The ghoul makes two Bite attacks.";
    const names = ["Claw", "Bite"];
    expect(await routineOf(names, 2, sentence, 0)).toEqual(["Claw"]);
    expect(await routineOf(names, 2, sentence, 1)).toEqual(["Bite", "Bite"]);
    const run = arenaRun(await base(), beast(names, 2, sentence));
    const state = fight(monster("m", "srd52:monster/beast"), hero(run));
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    expect(choosePolicy(decision, contextOf(run, state, LOW))).toBe(
      `monster:1|${PLAYER_ACTOR}`,
    );
  });

  it("keeps repeating the chosen attack when no routine is printed", async () => {
    expect(await routineOf(["Bite", "Claw"], 2, undefined, 1)).toEqual([
      "Claw",
      "Claw",
    ]);
  });

  const area = (
    fields: Readonly<Record<string, unknown>>,
    cost: unknown[],
  ) => ({
    name: "Breath",
    activation: {
      cost,
      targeting: {
        area: { shape: "cone", radius: 30 },
        range: "self",
        side: "enemy",
      },
      resolution: { kind: "save", ability: "wis", dc: { base: 10 }, ...fields },
    },
  });
  const sleep = {
    onFail: [
      {
        kind: "applyCondition",
        condition: "incapacitated",
        duration: { minutes: 1 },
      },
    ],
  };
  const heat = { damage: [{ amount: { dice: "1d6" }, type: "fire" }] };

  const picks = async (
    breath: unknown,
    party: readonly ((run: RunContext) => Actor)[],
  ): Promise<string> => {
    const run = arenaRun(await base(), {
      "srd52:monster/drake": dummy("srd52:monster/drake", {
        actions: [attackAction("Rend"), breath],
      }),
    });
    const state = fight(
      monster("d", "srd52:monster/drake"),
      ...party.map((make) => make(run)),
    );
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    return choosePolicy(decision, contextOf(run, state, LOW));
  };
  const free =
    (id: string, hp = 100) =>
    (run: RunContext): Actor =>
      hero(run, { id, hp });
  const asleep =
    (id: string) =>
    (run: RunContext): Actor => ({
      ...hero(run, { id }),
      activeEffects: [
        {
          sourceId: "monster:1",
          casterId: "d",
          ends: "spellDuration",
          modifier: { kind: "condition", condition: "incapacitated" },
        },
      ],
    });
  const BREATH = "monster:1|all";

  it("uses a condition-only area action until most foes already have the condition", async () => {
    const breath = area(sleep, ["action"]);
    expect(await picks(breath, [free(PLAYER_ACTOR), free("b")])).toBe(BREATH);
    expect(await picks(breath, [asleep(PLAYER_ACTOR), free("b")])).toBe(BREATH);
    expect(
      await picks(breath, [asleep(PLAYER_ACTOR), asleep("b"), free("c")]),
    ).not.toBe(BREATH);
    expect(await picks(breath, [asleep(PLAYER_ACTOR), asleep("b")])).not.toBe(
      BREATH,
    );
  });

  it("uses a damaging area action with no recharge only on more than one foe", async () => {
    const breath = area(heat, ["action"]);
    expect(await picks(breath, [free(PLAYER_ACTOR), free("b")])).toBe(BREATH);
    expect(await picks(breath, [free(PLAYER_ACTOR)])).not.toBe(BREATH);
  });

  it("always takes a recharged area attack while it's ready", async () => {
    const breath = area(heat, ["action", { resource: "breath" }]);
    expect(await picks(breath, [free(PLAYER_ACTOR)])).toBe(BREATH);
  });
});

describe("advantage and disadvantage against a target", () => {
  const attackFrom = (run: RunContext, state: DndState) => {
    const { dice, d20s } = countingD20s(LOW);
    const result = runAttackRoll(
      {
        attacker: PLAYER_ACTOR,
        actionId: "weapon:srd52:item/longsword",
        target: "a",
      },
      contextOf(run, state, dice),
    );
    return { result, d20s: d20s() };
  };

  it("makes Faerie Fire give Advantage to everyone attacking an outlined target", async () => {
    const run = arenaRun(await base(), {});
    const cast = settle(
      run,
      fight(hero(run, { spells: ["faerie-fire"] }), monster("a"), monster("b")),
      [act(PLAYER_ACTOR, `spell:${spell("faerie-fire")}|all`)],
      LOW,
    );
    expect(attackFrom(run, cast.state).d20s).toBe(2);
    const passed = settle(
      run,
      fight(hero(run, { spells: ["faerie-fire"] }), monster("a")),
      [act(PLAYER_ACTOR, `spell:${spell("faerie-fire")}|all`)],
      HIGH,
    );
    expect(attackFrom(run, passed.state).d20s).toBe(1);
  });

  it("makes Blur give Disadvantage, and it cancels with Advantage", async () => {
    const run = arenaRun(await base(), {});
    const blurred = {
      sourceId: `spell:${spell("blur")}`,
      casterId: "a",
      ends: "concentration" as const,
      modifier: {
        kind: "disadvantage" as const,
        on: "attacksAgainst" as const,
      },
    };
    const target = { ...monster("a"), activeEffects: [blurred] };
    expect(attackFrom(run, fight(hero(run), target)).d20s).toBe(2);
    const both = {
      ...target,
      activeEffects: [
        blurred,
        {
          ...blurred,
          sourceId: "other",
          modifier: {
            kind: "advantage" as const,
            on: "attacksAgainst" as const,
          },
        },
      ],
    };
    expect(attackFrom(run, fight(hero(run), both)).d20s).toBe(1);
  });

  it("spends Guiding Bolt's Advantage on the next attack roll, hit or miss", async () => {
    const run = arenaRun(await base(), {});
    const bolted = settle(
      run,
      fight(hero(run, { spells: ["guiding-bolt"] }), monster("a")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: `spell:${spell("guiding-bolt")}`,
            target: "a",
            critical: false,
            hadAdvantage: false,
            total: 30,
            natural: 15,
          },
        },
      ],
      LOW,
    );
    const first = attackFrom(run, bolted.state);
    expect(first.d20s).toBe(2);
    const events = first.result.events ?? [];
    expect(kinds(events)).toContain(`${NS}:effectEnded`);
    let after = bolted.state;
    for (const event of events) after = applyDndEvent(after, event);
    expect(attackFrom(run, after).d20s).toBe(1);
  });

  it("keeps a next-turn-end effect through the caster's next turn, then ends it", async () => {
    const run = arenaRun(await base(), {});
    expect(effectEnds({ until: "yourNextTurnEnd" })).toBe("casterNextTurnEnd");
    const marked = {
      ...monster("a"),
      activeEffects: [
        {
          sourceId: "s",
          casterId: PLAYER_ACTOR,
          ends: "casterNextTurnEnd" as const,
          modifier: {
            kind: "advantage" as const,
            on: "attacksAgainst" as const,
          },
        },
      ],
    };
    let state = fight(hero(run), marked);
    const advance = (): void => {
      state = applyDndEvent(state, dndEvent(`${NS}:turnAdvanced`, {}));
    };
    advance(); // the caster's casting turn ends
    expect(actor(state, "a").activeEffects).toHaveLength(1);
    advance(); // the caster's next turn starts
    expect(actor(state, "a").activeEffects).toHaveLength(1);
    advance(); // and ends
    expect(actor(state, "a").activeEffects).toEqual([]);
  });

  it("makes Vicious Mockery's Disadvantage last one attack", async () => {
    const run = arenaRun(await base(), {});
    const mocked = settle(
      run,
      fight(hero(run, { spells: ["vicious-mockery"] }), monster("a")),
      [act(PLAYER_ACTOR, `spell:${spell("vicious-mockery")}|a`)],
      LOW,
    );
    const roll = runAttackRoll(
      { attacker: "a", actionId: "monster:0", target: PLAYER_ACTOR },
      contextOf(run, mocked.state, LOW),
    );
    expect(kinds(roll.events ?? [])).toContain(`${NS}:effectEnded`);
  });
});

describe("how companions spend spell slots", () => {
  const choose = (run: RunContext, state: DndState): string => {
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    return choosePolicy(decision, contextOf(run, state, LOW));
  };

  it("spends a slot when the enemies left have more HP than the caster", async () => {
    const run = arenaRun(await base(), {});
    const picked = choose(
      run,
      fight(
        hero(run, { spells: ["magic-missile", "fire-bolt"], hp: 8 }),
        monster("a", "srd52:monster/dummy", 50),
      ),
    );
    expect(picked).toContain("magic-missile");
  });

  it("saves slots for a fight nearly won", async () => {
    const run = arenaRun(await base(), {});
    const picked = choose(
      run,
      fight(
        hero(run, { spells: ["magic-missile", "fire-bolt"], hp: 8 }),
        monster("a", "srd52:monster/dummy", 3),
      ),
    );
    expect(picked).not.toContain("magic-missile");
  });

  it("keeps a healer's last slot for healing", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run, {
      spells: ["cure-wounds", "guiding-bolt", "sacred-flame"],
    });
    const lastOne = {
      ...caster,
      hp: deriveStats(caster, run).maxHp,
      resourcesSpent: {
        "slot:1": 4,
        "slot:2": 3,
        "slot:3": 3,
        "slot:4": 3,
        "slot:5": 3,
        "slot:6": 2,
        "slot:7": 2,
        "slot:8": 1,
      },
    };
    expect(choose(run, fight(lastOne, monster("a")))).not.toContain(
      "guiding-bolt",
    );
    const twoLeft = {
      ...lastOne,
      resourcesSpent: { ...lastOne.resourcesSpent, "slot:8": 0 },
    };
    expect(choose(run, fight(twoLeft, monster("a")))).toContain("guiding-bolt");
  });

  it("sees no worth in healing one that can't regain Hit Points", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run, { spells: ["cure-wounds"] });
    // Down, so getting it up is worth its turns back.
    const hurt = { ...hero(run, { id: "ally" }), hp: 0 };
    const worth = (ally: Actor): number =>
      makeJudge(
        contextOf(run, fight(caster, ally, monster("a")), LOW),
        caster,
      ).worth(caster, `spell:${spell("cure-wounds")}`, ally.id, undefined);
    expect(worth(hurt)).toBeGreaterThan(0);
    // A death tyrant's Negative Energy Cone.
    const coned = {
      ...hurt,
      activeEffects: [
        {
          sourceId: "monster:12",
          casterId: "a",
          ends: "spellDuration" as const,
          modifier: { kind: "noHealing" as const },
        },
      ],
    };
    expect(worth(coned)).toBe(0);
  });

  it("won't drop one Concentration spell for another, or repeat a buff", async () => {
    const run = arenaRun(await base(), {});
    const concentrating = {
      ...hero(run, { spells: ["bless", "fire-bolt"], hp: 8 }),
      concentratingOn: "spell:other",
    };
    // The spell it holds is still on the foe.
    const held = {
      ...monster("a"),
      activeEffects: [
        {
          sourceId: "spell:other",
          casterId: PLAYER_ACTOR,
          ends: "spellDuration" as const,
          modifier: {
            kind: "condition" as const,
            condition: "restrained" as const,
          },
        },
      ],
    };
    expect(choose(run, fight(concentrating, held))).not.toContain("bless");
    const armored = {
      ...hero(run, { spells: ["mage-armor", "fire-bolt"], hp: 8 }),
      activeEffects: [
        {
          sourceId: `spell:${spell("mage-armor")}`,
          casterId: PLAYER_ACTOR,
          ends: "spellDuration" as const,
          modifier: {
            kind: "resistance" as const,
            damage: "fire" as const,
          },
        },
      ],
    };
    expect(choose(run, fight(armored, monster("a")))).not.toContain(
      "mage-armor",
    );
  });

  it("spends only one slot a turn", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run, { spells: ["hex", "magic-missile"], hp: 8 });
    const acted = {
      ...caster,
      budget: { ...caster.budget, action: false },
    };
    expect(choose(run, fight(acted, monster("a")))).toBe("pass");
  });

  it("smites only when the fight is worth a slot", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run, { spells: ["divine-smite"], hp: 8 });
    const decide = (hp: number): string => {
      const state = fight(caster, monster("a", "srd52:monster/dummy", hp));
      const settled = settle(
        run,
        state,
        [
          {
            kind: `${NS}:afterHit`,
            payload: {
              attacker: PLAYER_ACTOR,
              actionId: "weapon:srd52:item/longsword",
              target: "a",
              critical: false,
            },
          },
        ],
        LOW,
        (decision) => choosePolicy(decision, contextOf(run, state, LOW)),
      );
      return settled.events.length > 0 ? "smite" : "decline";
    };
    expect(decide(100)).toBe("smite");
    expect(decide(3)).toBe("decline");
  });
});

describe("class feature building blocks", () => {
  const feature = (id: string, fields: Readonly<Record<string, unknown>>) => ({
    [id]: { id, name: id, text: id, automation: "full", ...fields },
  });
  const modifier = (value: Readonly<Record<string, unknown>>) => ({
    passives: [{ kind: "modifier", modifier: value }],
  });

  it("applies a passive AC formula and flat bonus", async () => {
    const run = arenaRun(await base(), {
      ...feature(
        "srd52:feature/unarmored",
        modifier({
          kind: "acFormula",
          formula: {
            base: 10,
            add: [
              { kind: "abilityMod", ability: "dex" },
              { kind: "abilityMod", ability: "int" },
            ],
          },
        }),
      ),
      ...feature(
        "srd52:feature/defense",
        modifier({ kind: "bonus", to: "ac", amount: { bonus: { base: 1 } } }),
      ),
    });
    const plain = deriveStats(hero(run), run).ac;
    const unarmored = hero(run, { features: ["srd52:feature/unarmored"] });
    expect(deriveStats(unarmored, run).ac).toBe(plain + 3);
    const defended = hero(run, { features: ["srd52:feature/defense"] });
    expect(deriveStats(defended, run).ac).toBe(plain + 1);
  });

  it("applies passive resistance, vulnerability and immunity", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/tough", {
        passives: [
          {
            kind: "modifier",
            modifier: { kind: "resistance", damage: "fire" },
          },
          {
            kind: "modifier",
            modifier: { kind: "vulnerability", damage: "cold" },
          },
          {
            kind: "modifier",
            modifier: { kind: "immunity", damage: "poison" },
          },
        ],
      }),
    });
    expect(
      damageResponses(hero(run, { features: ["srd52:feature/tough"] }), run),
    ).toMatchObject({
      resistances: ["fire"],
      vulnerabilities: ["cold"],
      immunities: ["poison"],
    });
  });

  it("adds a passive bonus to attack rolls and saves", async () => {
    const run = arenaRun(await base(), {
      ...feature(
        "srd52:feature/archery",
        modifier({
          kind: "bonus",
          to: "attacks",
          amount: { bonus: { base: 2 } },
        }),
      ),
    });
    const totalWith = (features: readonly string[]): unknown => {
      const rolled = runAttackRoll(
        {
          attacker: PLAYER_ACTOR,
          actionId: "weapon:srd52:item/longsword",
          target: "a",
        },
        contextOf(run, fight(hero(run, { features }), monster("a")), {
          below: () => 0,
          roll: () => 10,
        }),
      );
      const report = (rolled.events ?? [])[0];
      return report && "payload" in report ? report.payload.total : undefined;
    };
    expect(totalWith(["srd52:feature/archery"])).toBe(
      Number(totalWith([])) + 2,
    );
  });

  it("gives Advantage from a passive flag", async () => {
    const run = arenaRun(await base(), {
      ...feature(
        "srd52:feature/keen",
        modifier({ kind: "advantage", on: "attacks" }),
      ),
    });
    const { dice, d20s } = countingD20s(LOW);
    runAttackRoll(
      {
        attacker: PLAYER_ACTOR,
        actionId: "weapon:srd52:item/longsword",
        target: "a",
      },
      contextOf(
        run,
        fight(hero(run, { features: ["srd52:feature/keen"] }), monster("a")),
        dice,
      ),
    );
    expect(d20s()).toBe(2);
  });

  it("lets scaling keys set a die count and a die size", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/sneak", {
        passives: [
          {
            kind: "extraDamage",
            dice: "1d6",
            diceCount: "sneakAttackD6",
            when: "advantage",
          },
        ],
      }),
      ...feature("srd52:feature/fist", {
        activations: [
          {
            cost: ["bonusAction"],
            targeting: { creatures: 1, range: 5, side: "enemy" },
            resolution: {
              kind: "attack",
              attack: { type: "weapon", ability: "dex" },
              damage: [
                {
                  amount: { dice: "1d4", dieSize: "martialArtsDie" },
                  type: "bludgeoning",
                },
              ],
            },
          },
        ],
      }),
    });
    // Sneak Attack wants a Finesse or Ranged weapon.
    const sneaky = hero(run, {
      features: ["srd52:feature/sneak"],
      inventory: ["srd52:item/shortsword"],
    });
    const sneak = settle(
      run,
      fight(sneaky, monster("a")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: "weapon:srd52:item/shortsword",
            target: "a",
            critical: false,
            hadAdvantage: true,
            total: 30,
            natural: 15,
          },
        },
      ],
      HIGH,
    );
    expect(damageOf(sneak.events, "a")).toEqual([8 + 18]); // 1d6 + 2 Dex, plus 3d6
    const puncher = hero(run, { features: ["srd52:feature/fist"] });
    const punch = settle(
      run,
      fight(puncher, monster("a")),
      [
        {
          kind: `${NS}:applyHit`,
          payload: {
            attacker: PLAYER_ACTOR,
            actionId: "feature:srd52:feature/fist:0",
            target: "a",
            critical: false,
            hadAdvantage: false,
            total: 30,
            natural: 15,
          },
        },
      ],
      HIGH,
    );
    // The d4 is replaced by the d8 held in martialArtsDie, plus Dex +2 is not in this amount.
    expect(damageOf(punch.events, "a")).toEqual([8]);
  });

  it("gives Sneak Attack for an ally beside the target only if the ally can act and the roll has no Disadvantage", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/sneak", {
        passives: [
          { kind: "extraDamage", dice: "3d6", when: "advantageOrAlly" },
        ],
      }),
    });
    const at = (who: Actor, x: number): Actor => ({
      ...who,
      position: { x, y: 0 },
    });
    const rogue = at(
      hero(run, {
        features: ["srd52:feature/sneak"],
        inventory: ["srd52:item/shortsword"],
      }),
      0,
    );
    const ally = at(hero(run, { id: "ally" }), 2);
    const dazed: Actor = {
      ...ally,
      activeEffects: [
        {
          sourceId: "monster:1",
          casterId: "a",
          ends: "spellDuration",
          modifier: { kind: "condition", condition: "incapacitated" },
        },
      ],
    };
    const dealt = (
      beside: Actor,
      roll: { hadAdvantage: boolean; hadDisadvantage?: boolean },
    ): number[] =>
      damageOf(
        settle(
          run,
          fight(rogue, beside, at(monster("a"), 1)),
          [
            {
              kind: `${NS}:applyHit`,
              payload: {
                attacker: PLAYER_ACTOR,
                actionId: "weapon:srd52:item/shortsword",
                target: "a",
                critical: false,
                total: 30,
                natural: 15,
                ...roll,
              },
            },
          ],
          HIGH,
        ).events,
        "a",
      );
    expect(dealt(ally, { hadAdvantage: false })).toEqual([8 + 18]);
    expect(dealt(dazed, { hadAdvantage: false })).toEqual([8]);
    expect(dealt(dazed, { hadAdvantage: true })).toEqual([8 + 18]);
    expect(dealt(ally, { hadAdvantage: false, hadDisadvantage: true })).toEqual(
      [8],
    );
    // A poisoned rogue's roll has Disadvantage, and its hit says so.
    const poisoned: Actor = {
      ...rogue,
      activeEffects: [
        {
          sourceId: "monster:1",
          casterId: "a",
          ends: "spellDuration",
          modifier: { kind: "condition", condition: "poisoned" },
        },
      ],
    };
    const rolled = runAttackRoll(
      {
        attacker: PLAYER_ACTOR,
        actionId: "weapon:srd52:item/shortsword",
        target: "a",
      },
      contextOf(run, fight(poisoned, ally, at(monster("a"), 1)), HIGH),
    );
    expect(rolled.frames?.at(-1)?.payload).toMatchObject({
      hadDisadvantage: true,
    });
  });

  it("adds a damage bonus to matching weapon attacks only", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/rage", {
        activations: [
          {
            cost: ["bonusAction"],
            targeting: { self: true },
            resolution: {
              kind: "automatic",
              effects: [
                {
                  kind: "modifier",
                  duration: { minutes: 10 },
                  modifier: {
                    kind: "damageBonus",
                    ability: "str",
                    amount: {
                      bonus: { add: [{ kind: "scaling", key: "rageDamage" }] },
                    },
                  },
                },
              ],
            },
          },
        ],
      }),
    });
    const raging = hero(run, {
      features: ["srd52:feature/rage"],
      spells: ["fire-bolt"],
    });
    const raged = settle(
      run,
      fight(raging, monster("a")),
      [act(PLAYER_ACTOR, `feature:srd52:feature/rage:0|${PLAYER_ACTOR}`)],
      HIGH,
    );
    const hit = (actionId: string): number[] =>
      damageOf(
        settle(
          run,
          raged.state,
          [
            {
              kind: `${NS}:applyHit`,
              payload: {
                attacker: PLAYER_ACTOR,
                actionId,
                target: "a",
                critical: false,
                hadAdvantage: false,
                total: 30,
                natural: 15,
              },
            },
          ],
          HIGH,
        ).events,
      );
    expect(hit("weapon:srd52:item/longsword")).toEqual([11]); // 1d10 (Versatile, no Shield) - 1 Str + 2
    expect(hit(`spell:${spell("fire-bolt")}`)).toEqual([10]);
  });

  it("gives Action Surge's action back", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/surge", {
        resources: [{ id: "surge", max: { base: 1 }, recharge: [] }],
        activations: [
          {
            cost: [{ resource: "surge" }],
            targeting: { self: true },
            resolution: {
              kind: "automatic",
              effects: [{ kind: "extraAction" }],
            },
          },
        ],
      }),
    });
    const fighter = hero(run, { features: ["srd52:feature/surge"] });
    const spent = { ...fighter, budget: { ...fighter.budget, action: false } };
    const state = fight(spent, monster("a"));
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    const picked = choosePolicy(decision, contextOf(run, state, LOW));
    expect(picked).toBe(`feature:srd52:feature/surge:0|${PLAYER_ACTOR}`);
    const surged = settle(run, state, [act(PLAYER_ACTOR, picked)], LOW);
    const after = actor(surged.state, PLAYER_ACTOR);
    expect(after.budget.action).toBe(true);
    expect(after.resourcesSpent.surge).toBe(1);
  });

  it("halves a hit with an Uncanny Dodge reaction, even a critical one", async () => {
    const dodge = feature("srd52:feature/dodge", {
      activations: [
        {
          cost: ["reaction"],
          trigger: { hitByAttack: true },
          targeting: { self: true },
          resolution: {
            kind: "automatic",
            effects: [{ kind: "reduceDamage", halve: true }],
          },
        },
      ],
    });
    const run = arenaRun(await base(), dodge);
    const state = fight(
      monster("a"),
      hero(run, { features: ["srd52:feature/dodge"] }),
    );
    const frames: Frame[] = [
      {
        kind: `${NS}:attackRoll`,
        payload: { attacker: "a", actionId: "monster:0", target: PLAYER_ACTOR },
      },
    ];
    const dodged = settle(run, state, frames, HIGH);
    expect(dodged.decisions[0]?.id).toContain(":reaction:");
    expect(damageOf(dodged.events, PLAYER_ACTOR)).toEqual([6]); // a critical's 2d6 is 12
    expect(actor(dodged.state, PLAYER_ACTOR).budget.reaction).toBe(false);
    const taken = settle(run, state, frames, HIGH, () => "decline");
    expect(damageOf(taken.events, PLAYER_ACTOR)).toEqual([12]);
  });

  it("takes a rolled amount off a hit with a Deflect Attacks reaction", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/deflect", {
        activations: [
          {
            cost: ["reaction"],
            trigger: { hitByAttack: true },
            targeting: { self: true },
            resolution: {
              kind: "automatic",
              effects: [
                { kind: "reduceDamage", amount: { bonus: { base: 5 } } },
              ],
            },
          },
        ],
      }),
    });
    const state = fight(
      monster("a"),
      hero(run, { features: ["srd52:feature/deflect"] }),
    );
    const deflected = settle(
      run,
      state,
      [
        {
          kind: `${NS}:attackRoll`,
          payload: {
            attacker: "a",
            actionId: "monster:0",
            target: PLAYER_ACTOR,
          },
        },
      ],
      HIGH,
    );
    expect(damageOf(deflected.events, PLAYER_ACTOR)).toEqual([7]);
  });

  it("sets Extra Attack from a passive, for weapons and not for spells", async () => {
    const run = arenaRun(await base(), {
      ...feature("srd52:feature/twice", {
        passives: [{ kind: "multiattack", attacks: 2 }],
      }),
    });
    const fighter = hero(run, {
      features: ["srd52:feature/twice"],
      spells: ["fire-bolt"],
    });
    expect(deriveStats(fighter, run).multiattack).toBe(2);
    const attacks = (answer: string): number =>
      (
        runTakeAction(
          { actor: PLAYER_ACTOR, answer },
          contextOf(run, fight(fighter, monster("a")), LOW),
        ).frames ?? []
      ).filter((frame) => frame.kind === `${NS}:attackRoll`).length;
    expect(attacks("weapon:srd52:item/longsword|a")).toBe(2);
    expect(attacks(`spell:${spell("fire-bolt")}|a`)).toBe(1);
  });

  it("limits a Turn Undead-style effect to the creature types it names", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/zombie": dummy("srd52:monster/zombie", {
        creatureType: "Undead",
      }),
      ...feature("srd52:feature/turn", {
        activations: [
          {
            cost: ["action"],
            targeting: {
              area: { shape: "emanation", radius: 30 },
              range: "self",
              side: "enemy",
              creatureTypes: ["undead"],
            },
            resolution: {
              kind: "automatic",
              effects: [
                {
                  kind: "applyCondition",
                  condition: "frightened",
                  duration: { minutes: 1 },
                },
              ],
            },
          },
        ],
      }),
    });
    expect(
      MonsterSchema.parse(run.content("srd52:monster/dummy")).creatureType,
    ).toBeUndefined();
    const cleric = hero(run, { features: ["srd52:feature/turn"] });
    const turn = "feature:srd52:feature/turn:0|all";
    const living = fight(cleric, monster("a"));
    expect(
      nextDndDecision(living, run)?.options.map((option) => option.id),
    ).not.toContain(turn);
    const state = fight(
      cleric,
      monster("a"),
      monster("z", "srd52:monster/zombie"),
    );
    expect(
      nextDndDecision(state, run)?.options.map((option) => option.id),
    ).toContain(turn);
    const turned = settle(run, state, [act(PLAYER_ACTOR, turn)], LOW);
    expect(actor(turned.state, "z").activeEffects).toHaveLength(1);
    expect(actor(turned.state, "a").activeEffects).toEqual([]);
  });

  it("aims a Trample-style action only at a creature with the condition it names", async () => {
    const run = arenaRun(
      await base(),
      feature("srd52:feature/trample", {
        activations: [
          {
            cost: ["action"],
            targeting: {
              creatures: 1,
              range: 5,
              side: "enemy",
              targetConditions: ["prone"],
            },
            resolution: {
              kind: "save",
              ability: "dex",
              dc: { base: 15 },
              damage: [{ amount: { dice: "2d10" }, type: "bludgeoning" }],
            },
          },
        ],
      }),
    );
    const trampler = hero(run, { features: ["srd52:feature/trample"] });
    const prone = {
      ...monster("p"),
      activeEffects: [
        {
          sourceId: "monster:0",
          casterId: "x",
          ends: "spellDuration" as const,
          modifier: { kind: "condition" as const, condition: "prone" as const },
        },
      ],
    };
    const options = nextDndDecision(
      fight(trampler, monster("a"), prone),
      run,
    )?.options.map((option) => option.id);
    expect(options).toContain("feature:srd52:feature/trample:0|p");
    expect(options).not.toContain("feature:srd52:feature/trample:0|a");
  });
});

describe("replay", () => {
  it("replays whole fights exactly, with the new spells cast along the way", async () => {
    // The Bonus Action ones first, since one slot a turn would leave them behind an Action's.
    const spells = [
      "hex",
      "divine-favor",
      "divine-smite",
      "searing-smite",
      "moonbeam",
      "spirit-guardians",
      "magic-missile",
      "scorching-ray",
      "eldritch-blast",
      "faerie-fire",
      "guiding-bolt",
      "fireball",
    ];
    const plain = await base();
    const pregen = PregenSchema.parse(plain.content("srd52:pregen/wizard"));
    const [first] = pregen.build.levels;
    if (!first) throw new Error("The pregen has no levels");
    const run = arenaRun(plain, {
      "srd52:pregen/wizard": {
        ...pregen,
        build: {
          ...pregen.build,
          levels: [
            {
              ...first,
              answers: [
                ...first.answers,
                { kind: "spells", values: spells.map(spell) },
              ],
            },
          ],
        },
      },
    });

    // Plays the wizard, trying each new spell once when it's on offer, and otherwise picks at random.
    const seen = new Set<string>();
    for (let index = 0; index < 12; index += 1) {
      const seed = `mechanics-${String(index)}`;
      const dice = createDice(rngFromSeed(`${seed}:choices`));
      const untried = new Set(spells);
      const started = startRun(run, seed);
      let { state, pending } = started;
      const inputs: Input[] = [{ kind: "start" }];
      for (let count = 0; pending && count < 300; count += 1) {
        const { options }: Decision = pending;
        const fresh = [...untried]
          .map((slug) =>
            options.find((option) => option.id.includes(spell(slug))),
          )
          .find((option) => option !== undefined);
        // Walking about once the action is spent only uses up the decisions, so random play doesn't.
        const picks = options.filter((option) => option.id !== MOVE);
        const chosen =
          options.find((option) => option.id === "srd52:pregen/wizard") ??
          fresh ??
          picks[dice.below(picks.length)] ??
          options[0];
        if (!chosen) throw new Error(`${pending.id} has no options`);
        for (const slug of untried) {
          if (chosen.id.includes(spell(slug))) untried.delete(slug);
        }
        const input: Input = {
          kind: "answer",
          decisionId: pending.id,
          optionId: chosen.id,
        };
        const outcome = step(run, state, input);
        if (!outcome.ok) throw new Error(outcome.error);
        ({ state, pending } = outcome);
        inputs.push(input);
        for (const event of outcome.events) {
          if (event.kind === `${NS}:effectAdded` && "payload" in event) {
            const added = event.payload as {
              effect: { modifier: { kind: string } };
            };
            seen.add(added.effect.modifier.kind);
          }
          if (event.kind === `${NS}:damaged`) seen.add("damaged");
        }
      }
      expect(replayInputs(run, seed, inputs).state).toStrictEqual(state);
      expect(StateSchema.parse(state.system)).toBeDefined();
    }
    expect(seen).toContain("zone");
    expect(seen).toContain("hitDamage");
    expect(seen).toContain("damaged");
  }, 240_000);

  it("gives the same events from the same seed for a seeded cast", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { spells: ["moonbeam"] }),
      monster("a"),
      monster("b"),
    );
    const once = (): Settled =>
      settle(
        run,
        state,
        [act(PLAYER_ACTOR, `spell:${spell("moonbeam")}|all`), endTurn, endTurn],
        createDice(rngFromSeed("same")),
      );
    expect(once().events).toStrictEqual(once().events);
    expect(once().state).toStrictEqual(once().state);
  });
});

describe("the 5-foot grid", () => {
  const at = (who: Actor, x: number, y: number): Actor => ({
    ...who,
    position: { x, y },
  });
  const onGrid = (...actors: readonly Actor[]): DndState => {
    const state = fight(...actors);
    if (!state.combat) throw new Error("No fight");
    return {
      ...state,
      combat: { ...state.combat, grid: { width: 12, height: 12 } },
    };
  };
  const sword = "weapon:srd52:item/longsword";

  it("starts the sides 30 feet apart", () => {
    const { positions } = placeSides(["hero", "ally"], ["goblin"]);
    expect(distanceFeet(positions.hero ?? null, positions.goblin ?? null)).toBe(
      30,
    );
  });

  it("offers a melee attack only within reach, and a move to close in", async () => {
    const run = arenaRun(await base(), {});
    const far = onGrid(at(hero(run), 0, 0), at(monster("a"), 5, 0));
    const options = nextDndDecision(far, run)?.options.map((item) => item.id);
    expect(options).not.toContain(`${sword}|a`);
    expect(options).toContain(MOVE);

    const moved = settle(
      run,
      far,
      [act(PLAYER_ACTOR, MOVE)],
      HIGH,
      () => "4,0",
    );
    expect(actor(moved.state, PLAYER_ACTOR).position).toEqual({ x: 4, y: 0 });
    expect(actor(moved.state, PLAYER_ACTOR).moved).toBe(20);
    expect(
      nextDndDecision(moved.state, run)?.options.map((item) => item.id),
    ).toContain(`${sword}|a`);
  });

  it("can't move further than its speed", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(at(hero(run), 0, 0), at(monster("a"), 11, 11));
    const [decision] = settle(
      run,
      state,
      [act(PLAYER_ACTOR, MOVE)],
      HIGH,
      () => "stay",
    ).decisions;
    const squares = (decision?.options ?? []).flatMap((item) => {
      const [x, y] = item.id.split(",").map(Number);
      return x === undefined || y === undefined ? [] : [{ x, y }];
    });
    expect(squares.length).toBeGreaterThan(0);
    for (const square of squares) {
      expect(distanceFeet({ x: 0, y: 0 }, square)).toBeLessThanOrEqual(30);
    }
  });

  it("gives an enemy an Opportunity Attack when the hero leaves its reach", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(at(hero(run), 0, 0), at(monster("a"), 1, 0));
    const left = settle(
      run,
      state,
      [act(PLAYER_ACTOR, MOVE)],
      HIGH,
      () => "0,4",
    );
    expect(actor(left.state, "a").budget.reaction).toBe(false);
    expect(damageOf(left.events, PLAYER_ACTOR).length).toBe(1);
    expect(actor(left.state, PLAYER_ACTOR).position).toEqual({ x: 0, y: 4 });

    const stayed = settle(
      run,
      state,
      [act(PLAYER_ACTOR, MOVE)],
      HIGH,
      () => "0,1",
    );
    expect(damageOf(stayed.events, PLAYER_ACTOR)).toEqual([]);
  });

  it("catches only the creatures near where a Fireball is aimed", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      at(hero(run, { spells: ["fireball"] }), 0, 0),
      at(monster("a"), 6, 6),
      at(monster("b"), 7, 7),
      at(monster("c"), 11, 0),
    );
    const cast = `spell:${spell("fireball")}|aim`;
    expect(
      nextDndDecision(state, run)?.options.map((item) => item.id),
    ).toContain(cast);
    const burned = settle(run, state, [act(PLAYER_ACTOR, cast)], LOW, (d) =>
      d.id.startsWith(`${NS}:aim:`) ? "6,6" : (d.options[0]?.id ?? ""),
    );
    expect(
      burned.decisions[0]?.options.find((o) => o.id === "6,6")?.label,
    ).toBe("G7: catches a and b");
    expect(damageOf(burned.events, "a").length).toBe(1);
    expect(damageOf(burned.events, "b").length).toBe(1);
    expect(damageOf(burned.events, "c")).toEqual([]);
  });

  it("tells the board each area's shape, so it can outline where it lands", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      at(hero(run, { spells: ["fireball"] }), 0, 0),
      at(monster("a"), 6, 6),
    );
    const board = dndUi.combat(state, run)?.board as {
      shapes: Record<string, unknown>;
    };
    expect(board.shapes[`spell:${spell("fireball")}`]).toEqual({
      area: { shape: "sphere", radius: 20 },
      range: 150,
      side: "enemy",
    });
  });

  it("warns the board which moves give an Opportunity Attack, with the route", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(at(hero(run), 0, 0), at(monster("a"), 1, 0));
    const board = dndUi.combat(state, run)?.board;
    const away = board?.moves.find((move) => move.x === 0 && move.y === 4);
    const near = board?.moves.find((move) => move.x === 0 && move.y === 1);
    expect(away?.provokes).toBe(1);
    expect(away?.path).toHaveLength(4);
    expect(away?.path.at(-1)).toEqual([0, 4]);
    expect(near?.provokes).toBe(0);
  });

  it("walks a monster into reach before it attacks", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(at(monster("a"), 0, 0), at(hero(run), 0, 5));
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    const context = contextOf(run, state, HIGH);
    expect(choosePolicy(decision, context)).toBe(MOVE);
    const walked = settle(run, state, [act("a", MOVE)], HIGH, (asked) =>
      choosePolicy(asked, contextOf(run, state, HIGH)),
    );
    expect(
      distanceFeet(actor(walked.state, "a").position, { x: 0, y: 5 }),
    ).toBe(5);
  });
});

describe("battle map ground, cover and light", () => {
  const at = (who: Actor, x: number, y: number): Actor => ({
    ...who,
    position: { x, y },
  });
  const sword = "weapon:srd52:item/longsword";
  const keysOf = (rows: readonly string[]) => ({
    walls: new Set(codeKeys(rows, "#")),
    cover: {
      half: new Set(codeKeys(rows, "h")),
      threeQuarters: new Set(codeKeys(rows, "t")),
    },
  });
  // A fight on a map drawn as rows of codes, with the light everywhere else.
  const onMap = (
    rows: readonly string[],
    actors: readonly Actor[],
    light: "bright" | "dim" | "dark" = "bright",
  ): DndState => {
    const state = fight(...actors);
    // A map needs two rows at least, so a one-row picture gets an open one below.
    const drawn =
      rows.length > 1 ? rows : [...rows, ".".repeat(rows[0]?.length ?? 0)];
    const y = drawn.findIndex((row) => /[^#]/.test(row));
    const open = [drawn[y]?.search(/[^#]/) ?? 0, y];
    const map = BattlemapSchema.parse({
      image: "assets/map.png",
      imageWidth: 100,
      imageHeight: 100,
      crop: { x: 0, y: 0, width: 100, height: 100 },
      columns: drawn[0]?.length ?? 0,
      rows: drawn.length,
      walls: drawn,
      light,
      // The starts only need to be open: the actors are placed by hand.
      party: [open],
      monsters: [open],
    });
    if (!state.combat) throw new Error("No fight");
    const terrain = terrainOf(map);
    return {
      ...state,
      combat: {
        ...state.combat,
        grid: { width: map.columns, height: map.rows },
        walls: codeKeys(drawn, "#"),
        ...(terrain ? { terrain } : {}),
      },
    };
  };
  const archer = (
    run: RunContext,
    id: string,
    fields: Record<string, unknown> = {},
  ): RunContext =>
    arenaRun(run, {
      [`srd52:monster/${id}`]: dummy(`srd52:monster/${id}`, {
        actions: [
          {
            name: "Shortbow",
            activation: {
              cost: ["action"],
              targeting: { creatures: 1, range: 30, side: "enemy" },
              resolution: {
                kind: "attack",
                attack: { type: "weapon", flatBonus: 4 },
                damage: [{ amount: { dice: "1d6" }, type: "piercing" }],
              },
            },
          },
        ],
        ...fields,
      }),
    });
  const reported = (events: readonly SystemEvent[]) =>
    events.flatMap((event) =>
      event.kind === `${NS}:rollReported` && "payload" in event
        ? [event.payload as { target: number; success: boolean }]
        : [],
    );

  it("keeps old maps valid and checks the new codes and light", () => {
    const map = {
      image: "assets/map.png",
      imageWidth: 300,
      imageHeight: 300,
      crop: { x: 0, y: 0, width: 300, height: 300 },
      columns: 3,
      rows: 3,
      walls: ["...", "##.", "..."],
      party: [[0, 0]],
      monsters: [[0, 2]],
    };
    const old = BattlemapSchema.parse(map);
    expect(terrainOf(old)).toBeNull(); // nothing marked, so the fight is as it was
    const marked = BattlemapSchema.parse({
      ...map,
      walls: ["~ht", "##d", "x.."],
      light: "dim",
    });
    expect(terrainOf(marked)).toEqual({
      difficult: ["0,0"],
      half: ["1,0"],
      threeQuarters: ["2,0"],
      dim: ["2,1"],
      dark: ["0,2"],
      light: "dim",
    });
    expect(
      BattlemapSchema.safeParse({ ...map, walls: ["..?", "##.", "..."] })
        .success,
    ).toBe(false);
    expect(BattlemapSchema.safeParse({ ...map, light: "gloomy" }).success).toBe(
      false,
    );
  });

  it("costs double to walk through difficult terrain", () => {
    const grid = { width: 8, height: 1 };
    const rough = new Set(["1,0", "2,0"]);
    const walk = reachableSquares(
      { x: 0, y: 0 },
      30,
      grid,
      new Set(),
      new Set(),
      rough,
    );
    const feet = (x: number) => walk.find((item) => item.square.x === x)?.feet;
    expect(feet(1)).toBe(10);
    expect(feet(2)).toBe(20);
    expect(feet(4)).toBe(30);
    expect(feet(5)).toBeUndefined();
    // Around is cheaper than through when there's room.
    const wide = reachableSquares(
      { x: 0, y: 1 },
      30,
      { width: 5, height: 3 },
      new Set(),
      new Set(),
      new Set(["1,1", "2,1"]),
    );
    const across = wide.find(
      (item) => item.square.x === 3 && item.square.y === 1,
    );
    expect(across?.feet).toBe(15);
    expect(across?.path.some((square) => square.y === 1 && square.x < 3)).toBe(
      false,
    );
  });

  it("keeps walking and sight from slipping between two wall corners", () => {
    // A wall drawn as a diagonal line of squares, with open squares on both sides of its pinch.
    const rows = ["...", ".#.", "#.."];
    const { walls, cover: squares } = keysOf(rows);
    const walk = reachableSquares(
      { x: 0, y: 1 },
      5,
      { width: 3, height: 3 },
      walls,
      new Set(),
      new Set(),
      walls,
    );
    expect(walk.some(({ square }) => square.x === 1 && square.y === 2)).toBe(
      false,
    );
    // Two creatures at the corners don't close it, as a creature may squeeze by.
    const past = reachableSquares(
      { x: 0, y: 1 },
      5,
      { width: 3, height: 3 },
      new Set(["1,1", "0,2"]),
      new Set(),
    );
    expect(past.some(({ square }) => square.x === 1 && square.y === 2)).toBe(
      true,
    );
    // A whole diagonal wall hides one side from the other, where lines through its pinches used to see.
    const line = keysOf(["...#", "..#.", ".#..", "#..."]);
    expect(
      coverBetween(
        { x: 0, y: 0 },
        { x: 3, y: 3 },
        line.walls,
        line.cover,
        new Set(),
      ),
    ).toBe("total");
    expect(
      coverBetween({ x: 0, y: 0 }, { x: 2, y: 0 }, walls, squares, new Set()),
    ).toBe(0);
  });

  it("opens the wall corner that is a start area's only way out, for walking and for sight", () => {
    // The party's corner leads out only between two wall corners, which meet at the point (2, 2).
    const rows = ["..#..", "..#..", "##...", "....."];
    const walls = codeKeys(rows, "#");
    const grid = { width: 5, height: 4 };
    const party = [{ x: 0, y: 0 }];
    const opened = openedCorners(walls, grid, party, [{ x: 4, y: 3 }]);
    expect(opened).toEqual(["2,2"]);
    const shut = new Set(walls);
    const open = wallSet({ walls, openCorners: opened });
    const walks = (corners: ReadonlySet<string>) =>
      reachableSquares(
        { x: 0, y: 0 },
        Infinity,
        grid,
        shut,
        new Set(),
        new Set(),
        corners,
      ).some(({ square }) => square.x === 4 && square.y === 3);
    expect(walks(shut)).toBe(false);
    expect(walks(open)).toBe(true);
    const nothing = {
      half: new Set<string>(),
      threeQuarters: new Set<string>(),
    };
    const sight = (corners: ReadonlySet<string>) =>
      coverBetween({ x: 0, y: 0 }, { x: 4, y: 3 }, corners, nothing, new Set());
    expect(sight(shut)).toBe("total");
    expect(sight(open)).toBe(5);
    // A party that can already walk to a foe, or one shut in by whole walls, opens nothing.
    expect(openedCorners(walls, grid, party, [{ x: 1, y: 1 }])).toEqual([]);
    const split = codeKeys(["..#..", "..#..", "..#.."], "#");
    expect(
      openedCorners(split, { width: 5, height: 3 }, party, [{ x: 4, y: 0 }]),
    ).toEqual([]);
  });

  it("works out cover from walls, cover squares and creatures in the way", () => {
    const cover = (
      rows: readonly string[],
      creatures: readonly string[] = [],
    ) => {
      const { walls, cover: squares } = keysOf(rows);
      return coverBetween(
        { x: 0, y: 1 },
        { x: 4, y: 1 },
        walls,
        squares,
        new Set(creatures),
      );
    };
    expect(cover([".....", ".....", "....."])).toBe(0);
    expect(cover([".....", "..#..", "....."])).toBe(2); // a pillar, as on the DMG's grid
    expect(cover(["..#..", "..#..", "..#.."])).toBe("total");
    expect(cover([".....", "..h..", "....."])).toBe(2);
    expect(cover([".....", "..t..", "....."])).toBe(5);
    expect(cover([".....", ".....", "....."], ["2,1"])).toBe(2);
    // Standing in a cover square gives nothing: only cover between the two counts.
    expect(cover([".....", "....h", "....."])).toBe(0);
    expect(
      coverBetween(
        { x: 0, y: 0 },
        null,
        new Set(),
        keysOf([]).cover,
        new Set(),
      ),
    ).toBe(0);
  });

  it("adds cover to AC against an attack, and to Dexterity saves", async () => {
    const run = arenaRun(await base(), {});
    const open = onMap(
      ["....."],
      [at(hero(run), 0, 0), at(monster("a"), 1, 0)],
    );
    const hit = settle(run, open, [act(PLAYER_ACTOR, `${sword}|a`)], HIGH);
    expect(reported(hit.events)[0]?.target).toBe(10);

    const shot = archer(run, "archer");
    const behind = onMap(
      ["..t.."],
      [at(monster("b", "srd52:monster/archer"), 0, 0), at(hero(shot), 4, 0)],
    );
    const covered = settle(shot, behind, [act("b", "monster:0|player")], HIGH);
    const ac = deriveStats(actor(behind, PLAYER_ACTOR), shot).ac;
    expect(reported(covered.events)[0]?.target).toBe(ac + 5);

    const spit = arenaRun(await base(), {
      "srd52:monster/spitter": dummy("srd52:monster/spitter", {
        actions: [
          {
            name: "Spit",
            activation: {
              cost: ["action"],
              targeting: { creatures: 1, range: 30, side: "enemy" },
              resolution: {
                kind: "save",
                ability: "dex",
                dc: { base: 15 },
                damage: [{ amount: { dice: "1d6" }, type: "acid" }],
              },
            },
          },
        ],
      }),
    });
    const player = hero(spit);
    // A roll that fails by one in the open, and passes with half cover.
    const natural = 14 - saveBonus(deriveStats(player, spit), "dex");
    const dice: Dice = {
      below: () => 0,
      roll: (sides) => (sides === 20 ? natural : 1),
    };
    const spat = (rows: readonly string[]) =>
      damageOf(
        settle(
          spit,
          onMap(rows, [
            at(monster("s", "srd52:monster/spitter"), 0, 0),
            at(player, 4, 0),
          ]),
          [act("s", "monster:0|player")],
          dice,
        ).events,
        PLAYER_ACTOR,
      );
    expect(spat(["....."])).toEqual([1]);
    expect(spat(["..h.."])).toEqual([]);
  });

  it("can't target a creature behind total cover", async () => {
    const run = archer(await base(), "archer");
    const state = onMap(
      ["..#..", "..#..", "..#.."],
      [at(monster("b", "srd52:monster/archer"), 0, 1), at(hero(run), 4, 1)],
    );
    const options = nextDndDecision(state, run)?.options.map((item) => item.id);
    expect(options).not.toContain("monster:0|player");
    const peek = onMap(
      ["..#..", "..#..", "....."],
      [at(monster("b", "srd52:monster/archer"), 0, 1), at(hero(run), 4, 1)],
    );
    expect(
      nextDndDecision(peek, run)?.options.map((item) => item.id),
    ).toContain("monster:0|player");
  });

  it("hides creatures in darkness from those without Darkvision", async () => {
    const run = archer(await base(), "seer", {
      text: "Senses Darkvision 60 ft.; Passive Perception 10",
    });
    const player = hero(run);
    expect(darkvisionOf(player, run)).toBe(0); // a Human
    const seer = monster("v", "srd52:monster/seer");
    expect(darkvisionOf(seer, run)).toBe(60);
    expect(darkvisionOf(monster("a"), run)).toBe(0);
    const dwarf: Actor =
      player.source.kind === "character" && player.source.build
        ? {
            ...player,
            source: {
              ...player.source,
              build: {
                ...player.source.build,
                speciesId: "srd52:species/dwarf",
              },
            },
          }
        : player;
    expect(darkvisionOf(dwarf, run)).toBe(120); // the SRD Dwarf's Darkvision

    const dark = onMap(["....."], [at(player, 0, 0), at(seer, 1, 0)], "dark");
    expect(seeing(player, { x: 1, y: 0 }, dark, run)).toBe("none");
    expect(seeing(seer, { x: 0, y: 0 }, dark, run)).toBe("dim");
    // The hero can't see the seer: Disadvantage, so two d20s and no Advantage.
    const swing = countingD20s(HIGH);
    const swung = settle(
      run,
      dark,
      [act(PLAYER_ACTOR, `${sword}|v`)],
      swing.dice,
    );
    expect(swing.d20s()).toBe(2);
    expect(reported(swung.events)).toHaveLength(1);
    // The seer sees the hero, who can't see it back: Advantage, from far enough not to be crowded.
    const apart = onMap(["....."], [at(player, 0, 0), at(seer, 4, 0)], "dark");
    const shoot = countingD20s(HIGH);
    const shot = settle(run, apart, [act("v", "monster:0|player")], shoot.dice);
    expect(shoot.d20s()).toBe(2);
    expect(shot.events.some((event) => event.kind === `${NS}:damaged`)).toBe(
      true,
    );
    // In bright light, one d20 each.
    const lit = countingD20s(HIGH);
    settle(
      run,
      onMap(["....."], [at(player, 0, 0), at(seer, 1, 0)]),
      [act(PLAYER_ACTOR, `${sword}|v`)],
      lit.dice,
    );
    expect(lit.d20s()).toBe(1);
  });

  it("gives Disadvantage on sight-based Perception into dim light", async () => {
    const run = await base();
    const player = hero(run);
    const state = onMap(["..d.x"], [at(player, 0, 0)]);
    expect(seeing(player, { x: 1, y: 0 }, state, run)).toBe("clear");
    expect(seeing(player, { x: 2, y: 0 }, state, run)).toBe("dim");
    expect(seeing(player, { x: 4, y: 0 }, state, run)).toBe("none");
  });

  it("tells the board the terrain, move costs through it and each foe's cover", async () => {
    const run = arenaRun(await base(), {});
    const state = onMap(
      ["~~....", "......", "..h..."],
      [at(hero(run), 0, 2), at(monster("a"), 4, 2)],
    );
    const board = dndUi.combat(state, run)?.board;
    expect(board?.terrain?.difficult).toEqual(["0,0", "1,0"]);
    expect(board?.cover).toEqual({ a: 2 });
    expect(
      board?.moves.find((move) => move.x === 0 && move.y === 0)?.feet,
    ).toBe(15); // 5 to the diagonal, then 10 into the rough square
    expect(
      board?.moves.find((move) => move.x === 0 && move.y === 1)?.feet,
    ).toBe(5);
  });

  it("steps into cover and around difficult terrain", async () => {
    const run = archer(await base(), "archer");
    const player = hero(run);
    const spot = { x: 0, y: 2 };
    // A monster closing to shoot picks a square that's behind the half wall.
    const shooting = onMap(
      [
        "............",
        "............",
        "....h.......",
        "............",
        "............",
      ],
      [
        at(monster("b", "srd52:monster/archer"), 11, 2),
        at(player, spot.x, spot.y),
      ],
    );
    const step = settle(run, shooting, [act("b", MOVE)], HIGH, (asked) =>
      choosePolicy(asked, contextOf(run, shooting, HIGH)),
    );
    const archerNow = actor(step.state, "b");
    expect(distanceFeet(archerNow.position, spot)).toBeLessThanOrEqual(30);
    expect(coverFor(step.state, spot, archerNow, [PLAYER_ACTOR])).toBe(2);

    // A melee monster ends beside the hero on firm ground.
    const rough = onMap(
      [".....", ".~...", "....."],
      [at(monster("a"), 4, 1), at(player, 0, 1)],
    );
    const walked = settle(
      arenaRun(run, {}),
      rough,
      [act("a", MOVE)],
      HIGH,
      (asked) => choosePolicy(asked, contextOf(run, rough, HIGH)),
    );
    const there = actor(walked.state, "a").position;
    expect(distanceFeet(there, { x: 0, y: 1 })).toBe(5);
    expect(there).not.toEqual({ x: 1, y: 1 });
  });

  it("walks round a long wall to get a line on a foe it can't see through it", async () => {
    const run = archer(await base(), "archer");
    // In bow range, but the wall runs further than one move: straight-line distance would only lead away.
    const corridor = onMap(
      [
        "######",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        ".#....",
        "......",
      ],
      [at(monster("b", "srd52:monster/archer"), 0, 1), at(hero(run), 3, 1)],
    );
    const decision = nextDndDecision(corridor, run);
    if (!decision) throw new Error("No decision");
    expect(decision.options.map((item) => item.id)).not.toContain(
      "monster:0|player",
    );
    const context = contextOf(run, corridor, HIGH);
    expect(choosePolicy(decision, context)).toBe(MOVE);
    const walked = settle(run, corridor, [act("b", MOVE)], HIGH, (asked, now) =>
      choosePolicy(asked, contextOf(run, now, HIGH)),
    );
    expect(actor(walked.state, "b").position).toEqual({ x: 0, y: 7 });
  });

  it("goes for a foe in the open before one behind three-quarters cover", async () => {
    const run = archer(await base(), "archer");
    const state = onMap(
      [".....", "..t..", "....."],
      [
        at(monster("b", "srd52:monster/archer"), 0, 1),
        at(hero(run, { hp: 5 }), 4, 1),
        at(hero(run, { id: "ally", hp: 50 }), 2, 2), // off the line through the cover
      ],
    );
    const decision = nextDndDecision(state, run);
    if (!decision) throw new Error("No decision");
    expect(choosePolicy(decision, contextOf(run, state, HIGH))).toBe(
      "monster:0|ally",
    );
  });

  it("ends a stand-off, where neither side can reach the other, though the player is down and stable", async () => {
    // Before, the turns came round for ever with no decision for the player, and the kernel gave up.
    const run = arenaRun(await base(), {});
    const fallen = {
      ...hero(run),
      hp: 0,
      deathSaves: { successes: 3, failures: 0 },
    };
    const party = [fallen, hero(run, { id: "ally" })];
    // Drawn by hand, as a book map's check refuses one whose party can't walk to a foe.
    const battlemap: Battlemap = {
      image: "assets/map.png",
      imageWidth: 700,
      imageHeight: 300,
      crop: { x: 0, y: 0, width: 700, height: 300 },
      columns: 7,
      rows: 3,
      walls: ["...#...", "...#...", "...#..."],
      party: [
        [0, 1],
        [1, 1],
      ],
      monsters: [[6, 1]],
    };
    const play = (canFlee: boolean) => {
      const started = startCombat(
        {
          id: "e",
          monsters: [{ monster: "srd52:monster/dummy", count: 1 }],
          battlemap,
          loot: { gold: 10, items: [] },
        },
        contextOf(run, fight(...party), HIGH),
        { canFlee, defeatContinues: false },
      );
      let state = (started.events ?? []).reduce<DndState>(
        (current, event) => applyDndEvent(current, event),
        {
          actors: Object.fromEntries(party.map((item) => [item.id, item])),
          combat: null,
        },
      );
      const dice = createDice(rngFromSeed("stand-off"));
      const events: SystemEvent[] = [];
      let turns = 0;
      for (; turns < 200 && state.combat; turns += 1) {
        const decision = nextDndDecision(state, run);
        if (!decision) break;
        const answer = (asked: Decision, now: DndState): string =>
          choosePolicy(asked, contextOf(run, now, dice));
        const result = settle(
          run,
          state,
          [
            {
              kind: decision.resume.kind,
              payload: {
                ...decision.resume.payload,
                answer: answer(decision, state),
              },
            },
          ],
          dice,
          answer,
        );
        events.push(...result.events);
        state = result.state;
      }
      expect(state.combat).toBeNull();
      expect(turns).toBeLessThanOrEqual(STAND_OFF_ROUNDS * 2 + 2);
      expect(kinds(events)).not.toContain(`${NS}:treasureFound`);
      return events.find((event) => event.kind === "encounterEnded");
    };
    // The party withdraws where the story lets it flee, and otherwise the story goes on as after a win.
    expect(play(true)).toMatchObject({ outcome: "flee" });
    expect(play(false)).not.toHaveProperty("outcome");
  });

  it("keeps a stand-off calm while only Temporary Hit Points take damage", async () => {
    // Before, refreshed Temporary Hit Points soaking every small hit kept the fight going for ever (#195).
    const run = arenaRun(await base(), {});
    const start = fight({ ...hero(run), tempHp: 5 });
    const calm: DndState = {
      ...start,
      combat: start.combat && { ...start.combat, calmRounds: 3 },
    };
    const hit = (amount: number) =>
      applyDndEvent(
        calm,
        dndEvent(`${NS}:damaged`, {
          actor: PLAYER_ACTOR,
          amount,
          type: "fire",
          critical: false,
          massive: false,
        }),
      ).combat?.calmRounds;
    expect(hit(5)).toBe(3);
    expect(hit(6)).toBeUndefined();
  });

  it("plays a whole fight on a map with cover to the end", async () => {
    const run = archer(await base(), "archer", { hp: 12 });
    const party = [hero(run), hero(run, { id: "ally" })];
    const rows = ["........", "..h..t..", "...##...", "..~~~...", "........"];
    const battlemap = BattlemapSchema.parse({
      image: "assets/map.png",
      imageWidth: 800,
      imageHeight: 500,
      crop: { x: 0, y: 0, width: 800, height: 500 },
      columns: 8,
      rows: 5,
      walls: rows,
      party: [
        [0, 4],
        [1, 4],
      ],
      monsters: [
        [6, 0],
        [7, 0],
      ],
    });
    const started = startCombat(
      {
        id: "e",
        monsters: [{ monster: "srd52:monster/archer", count: 2 }],
        battlemap,
      },
      contextOf(run, fight(...party), HIGH),
      { canFlee: false, defeatContinues: false },
    );
    let state = (started.events ?? []).reduce<DndState>(
      (current, event) => applyDndEvent(current, event),
      {
        actors: Object.fromEntries(party.map((item) => [item.id, item])),
        combat: null,
      },
    );
    expect(state.combat?.terrain?.half).toEqual(["2,1"]);
    const dice = createDice(rngFromSeed("cover"));
    const events: SystemEvent[] = [];
    for (let turn = 0; turn < 200 && state.combat; turn += 1) {
      const decision = nextDndDecision(state, run);
      if (!decision) break;
      const answer = (asked: Decision, now: DndState): string =>
        choosePolicy(asked, contextOf(run, now, dice));
      const result = settle(
        run,
        state,
        [
          {
            kind: decision.resume.kind,
            payload: {
              ...decision.resume.payload,
              answer: answer(decision, state),
            },
          },
        ],
        dice,
        answer,
      );
      events.push(...result.events);
      state = result.state;
    }
    // Someone shot past the half wall or the pillar, against AC raised by cover.
    const heroAc = deriveStats(actor(state, PLAYER_ACTOR), run).ac;
    expect(reported(events).map((roll) => roll.target)).toContain(heroAc + 2);
    expect(state.combat).toBeNull();
    expect(reported(events).length).toBeGreaterThan(0);
  });

  it("shows the encounter's map picture for a fight saved before it had one, on the same squares only", async () => {
    const run = archer(await base(), "archer", { hp: 12 });
    const party = [hero(run)];
    const battlemap = BattlemapSchema.parse({
      image: "assets/map.png",
      imageWidth: 800,
      imageHeight: 500,
      crop: { x: 100, y: 0, width: 600, height: 500 },
      columns: 6,
      rows: 5,
      walls: ["......", "......", "......", "......", "......"],
      party: [[0, 4]],
      monsters: [[5, 0]],
    });
    const encounter = {
      id: "e",
      monsters: [{ monster: "srd52:monster/archer", count: 1 }],
      battlemap,
    };
    const started = startCombat(
      encounter,
      contextOf(run, fight(...party), HIGH),
      {
        canFlee: false,
        defeatContinues: false,
      },
    );
    // The older shape: the stored start of the fight has squares but no picture.
    const older = (started.events ?? []).map((event) => {
      if (event.kind !== `${NS}:combatStarted`) return event;
      const payload = { ...(event.payload as { map?: unknown }) };
      delete payload.map;
      return { ...event, payload };
    });
    const state = older.reduce<DndState>(
      (current, event) => applyDndEvent(current, event),
      {
        actors: Object.fromEntries(party.map((item) => [item.id, item])),
        combat: null,
      },
    );
    expect(state.combat?.map).toBeUndefined();
    const picture = {
      image: "assets/map.png",
      imageWidth: 800,
      imageHeight: 500,
      crop: { x: 100, y: 0, width: 600, height: 500 },
    };
    const mapFor = (found: unknown): unknown =>
      dndUi.combat(state, run, (id) => (id === "e" ? found : undefined))?.board
        .map;
    expect(mapFor(encounter)).toEqual(picture);
    expect(dndUi.combat(state, run)?.board.map).toBeNull();
    // A map redrawn to other squares would put the tokens in the wrong places.
    expect(
      mapFor({ ...encounter, battlemap: { ...battlemap, rows: 6 } }),
    ).toBeNull();
    // A stored picture wins over the encounter's current one.
    const stored = { ...picture, image: "assets/old.png" };
    const withMap = {
      ...state,
      combat: state.combat && { ...state.combat, map: stored },
    };
    expect(dndUi.combat(withMap, run, () => encounter)?.board.map).toEqual(
      stored,
    );
  });
});

describe("difficulty helpers", () => {
  it("builds a pregen on the fullest class of its name when two books have one", async () => {
    const run = await base();
    const wizard = ClassSchema.parse(run.content("srd52:class/wizard"));
    const [first] = wizard.levels;
    if (!first) throw new Error("The wizard has no levels");
    // A second book's Wizard whose id sorts first, as the Handbook's does before the SRD's.
    const unsorted = arenaRun(run, {
      "a-book:class/wizard": {
        ...wizard,
        id: "a-book:class/wizard",
        levels: Array.from({ length: 20 }, (_, index) => ({
          ...first,
          level: index + 1,
        })),
      },
    });
    // The real loader sorts content ids, so the test does too.
    const fuller = {
      ...unsorted,
      contentIds: () => [...unsorted.contentIds()].sort(),
    };
    const chosen = fuller.system.frames[`${NS}:characterChosen`]?.run(
      { answer: "srd52:pregen/wizard" },
      contextOf(fuller, { actors: {}, combat: null }, HIGH),
    );
    const event = chosen?.events?.find(
      (item) => item.kind === `${NS}:characterChosen`,
    );
    const build = (event && "payload" in event ? event.payload : {}) as {
      build?: { levels: readonly { classId: string }[] };
    };
    expect(build.build?.levels.map((level) => level.classId)).toEqual([
      "a-book:class/wizard",
    ]);
  });

  it("flees a fight the party clearly can't win, when fleeing is offered", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(
      hero(run, { hp: 5 }),
      monster("a", "srd52:monster/dummy", 500),
    );
    const fleeing: DndState = state.combat
      ? { ...state, combat: { ...state.combat, canFlee: true } }
      : state;
    const decision = nextDndDecision(fleeing, run);
    if (!decision) throw new Error("No decision");
    expect(choosePolicy(decision, contextOf(run, fleeing, HIGH))).toBe("flee");
  });
});

describe("the difficulty setting", () => {
  it("cuts the damage the party takes to a third on Story and adds half on Hard", async () => {
    const run = arenaRun(await base(), {});
    const party = hero(run);
    const foe = monster("a");
    const taken = (difficulty: "story" | "normal" | "hard", target: Actor) =>
      damageEvents(
        target,
        10,
        "slashing",
        false,
        contextOf(run, { ...fight(party, foe), difficulty }, HIGH),
      ).map((event) => ("payload" in event ? event.payload.amount : 0));
    expect(taken("story", party)).toEqual([3]);
    expect(taken("normal", party)).toEqual([10]);
    expect(taken("hard", party)).toEqual([15]);
    expect(taken("story", foe)).toEqual([10]); // monsters take what the dice say
  });

  it("cuts the party's share in a fight far beyond it just enough, and leaves a fair fight alone", async () => {
    const brute = "srd52:monster/brute";
    const run = arenaRun(await base(), {
      [brute]: dummy(brute, {
        actions: [
          {
            name: "Maul",
            activation: {
              cost: ["action"],
              targeting: { creatures: 1, range: 5, side: "enemy" },
              resolution: {
                kind: "attack",
                attack: { type: "weapon", flatBonus: 6 },
                damage: [{ amount: { dice: "4d12" }, type: "bludgeoning" }],
              },
            },
          },
        ],
      }),
    });
    const party = hero(run);
    const share = (state: DndState): number =>
      damageToPartyFor(contextOf(run, state, HIGH));
    expect(share(fight(party, monster("a", undefined, 5)))).toBe(1);
    expect(
      share({
        ...fight(party, monster("a", undefined, 5)),
        difficulty: "story",
      }),
    ).toBeCloseTo(1 / 3);
    // One hero against a brute would lose; at the lowered share the fight is as hard as Normal allows.
    const hopeless = fight(party, monster("a", brute, 60));
    const lowered = share(hopeless);
    expect(lowered).toBeLessThan(1);
    const combat = hopeless.combat && {
      ...hopeless.combat,
      damageToParty: lowered,
    };
    const judged = makeJudge(
      contextOf(run, { ...hopeless, combat }, HIGH),
      party,
    );
    expect(judged.pressure).toBeCloseTo(MOST_PRESSURE.normal);
    // The run ends with the player, so a player near 0 HP beside a healthy ally lowers it further.
    const ally = hero(run, { id: "ally" });
    const healthy = share(fight(party, ally, monster("a", brute, 60)));
    const frail = share(
      fight({ ...party, hp: 5 }, { ...ally, hp: 195 }, monster("a", brute, 60)),
    );
    expect(frail).toBeLessThan(healthy);
  });

  it("eases off a run going badly: a fight the player barely lived through lowers the next one's share, easy fights win it back, and Story stays put", async () => {
    const run = arenaRun(await base(), {});
    const party = hero(run);
    const maxHp = deriveStats(party, contextOf(run, fight(party), HIGH)).maxHp;
    const ended = (
      state: DndState,
      outcome?: "defeat" | "flee",
    ): number | undefined => {
      const [event] = easeEvents(state, contextOf(run, state, HIGH), outcome);
      return event && "payload" in event
        ? (event.payload as { ease: number }).ease
        : undefined;
    };
    // The player fell to a tenth of their Hit Points, though healed back up since.
    const close = fight(party, monster("a", undefined, 5));
    const scraped = {
      ...close,
      combat: close.combat && {
        ...close.combat,
        lowest: Math.floor(maxHp / 10),
      },
    };
    const eased = ended(scraped);
    expect(eased).toBeLessThan(1);
    expect(eased).toBeGreaterThanOrEqual(EASE.least);
    expect(ended(close, "flee")).toBeCloseTo(Math.exp(-EASE.target), 3);
    // An easy fight after it, ended unhurt, brings it back up, never past 1.
    expect(ended({ ...close, ease: eased })).toBe(1);
    expect(ended(close)).toBeUndefined();
    expect(ended({ ...scraped, difficulty: "story" })).toBeUndefined();
    // The next fight's share follows it, on Hard too; Story ignores it.
    const share = (state: DndState): number =>
      damageToPartyFor(contextOf(run, state, HIGH));
    expect(share({ ...close, ease: 0.6 })).toBeCloseTo(0.6);
    expect(share({ ...close, ease: 0.6, difficulty: "hard" })).toBeCloseTo(0.9);
    expect(share({ ...close, ease: 0.6, difficulty: "story" })).toBeCloseTo(
      1 / 3,
    );
    // Every event keeps the player's fewest Hit Points this fight.
    const hurt = applyDndEvent(
      fight({ ...party, hp: 7 }, monster("a", undefined, 5)),
      dndEvent(`${NS}:easeChanged`, { ease: 1 }),
    );
    expect(hurt.combat?.lowest).toBe(7);
    expect(
      applyDndEvent(
        {
          ...hurt,
          actors: { ...hurt.actors, [PLAYER_ACTOR]: { ...party, hp: 9 } },
        },
        dndEvent(`${NS}:easeChanged`, { ease: 1 }),
      ).combat?.lowest,
    ).toBe(7);
  });

  it("counts the turns Eye Rays take from the party, which their damage misses", async () => {
    const gazer = (onFail: readonly unknown[]) =>
      dummy("srd52:monster/gazer", {
        actions: [
          {
            name: "Eye Rays",
            activation: {
              cost: ["action"],
              targeting: { creatures: 1, range: 120, side: "enemy" },
              resolution: {
                kind: "automatic",
                effects: [
                  {
                    kind: "randomAction",
                    of: ["Hold Ray", "Zap Ray"],
                    times: 2,
                  },
                ],
              },
            },
          },
          ...["Hold Ray", "Zap Ray"].map((name) => ({
            name,
            rolled: true,
            activation: {
              cost: [],
              targeting: { creatures: 1, range: 120, side: "enemy" },
              resolution: {
                kind: "save",
                ability: "con",
                dc: { base: 15, add: [] },
                damage: [{ amount: { dice: "2d6" }, type: "force" }],
                onSuccessDamage: "half",
                onFail: name === "Hold Ray" ? onFail : [],
              },
            },
          })),
        ],
      });
    const pressure = (onFail: readonly unknown[]): number => {
      const run = arenaRun(base0, {
        "srd52:monster/gazer": gazer(onFail),
      });
      const party = hero(run);
      return makeJudge(
        contextOf(
          run,
          fight(party, monster("a", "srd52:monster/gazer", 60)),
          HIGH,
        ),
        party,
      ).pressure;
    };
    const base0 = await base();
    const paralyzing = [
      {
        kind: "applyCondition",
        condition: "paralyzed",
        duration: { minutes: 1 },
        repeatSave: true,
      },
    ];
    expect(pressure(paralyzing)).toBeGreaterThan(pressure([]) * 1.3);
  });

  it("counts the Advantage a fight's opening positions don't show yet", async () => {
    const bite = (onHit: readonly unknown[]) => ({
      name: "Bite",
      activation: {
        cost: ["action"],
        targeting: { creatures: 1, range: 5, side: "enemy" },
        resolution: {
          kind: "attack",
          attack: { type: "weapon", flatBonus: 0 },
          damage: [{ amount: { dice: "2d6" }, type: "piercing" }],
          onHit,
        },
      },
    });
    const knock = [
      { kind: "applyCondition", condition: "prone", duration: { minutes: 1 } },
    ];
    const run = arenaRun(await base(), {
      "srd52:monster/biter": dummy("srd52:monster/biter", {
        actions: [bite([])],
        multiattack: 2,
      }),
      "srd52:monster/tripper": dummy("srd52:monster/tripper", {
        actions: [bite(knock)],
        multiattack: 2,
      }),
      "srd52:monster/packer": dummy("srd52:monster/packer", {
        actions: [bite([])],
        multiattack: 2,
        passives: [{ kind: "packTactics" }],
      }),
    });
    // Everyone starts apart, as a fight does.
    const at = (who: Actor, x: number): Actor => ({
      ...who,
      position: { x, y: 0 },
    });
    const party = at(hero(run), 0);
    const threat = (
      foe: string,
      target = party,
      ...others: Actor[]
    ): number => {
      const actor = at(monster("m", foe), 6);
      return makeJudge(
        contextOf(run, fight(target, actor, ...others), HIGH),
        target,
      ).threat(actor);
    };
    const plain = threat("srd52:monster/biter");
    const prone: Actor = {
      ...party,
      activeEffects: [
        {
          sourceId: "x",
          casterId: "m",
          ends: "spellDuration",
          modifier: { kind: "condition", condition: "prone" },
        },
      ],
    };
    // A bite is made from beside its target, so a prone one is easier to hit, not harder.
    expect(threat("srd52:monster/biter", prone)).toBeGreaterThan(plain);
    // The second bite counts the chance the first knocked the target down.
    expect(threat("srd52:monster/tripper")).toBeGreaterThan(plain);
    // A pack's ally will close in beside the target.
    expect(threat("srd52:monster/packer")).toBeCloseTo(plain);
    expect(
      threat("srd52:monster/packer", party, at(monster("friend"), 9)),
    ).toBeGreaterThan(plain);
  });

  it("takes the share the fight started with", async () => {
    const run = arenaRun(await base(), {});
    const party = hero(run);
    const foe = monster("a");
    const started = applyDndEvent(
      { actors: { [party.id]: party }, combat: null },
      dndEvent(`${NS}:combatStarted`, {
        encounter: "arena",
        monsters: [foe],
        order: [party.id, foe.id],
        damageToParty: 0.5,
      }),
    );
    expect(started.combat?.damageToParty).toBe(0.5);
    const taken = damageEvents(
      party,
      10,
      "slashing",
      false,
      contextOf(run, started, HIGH),
    );
    expect(
      taken.map((event) => ("payload" in event ? event.payload.amount : 0)),
    ).toEqual([5]);
  });

  it("keeps the difficulty through the start and end of a fight", async () => {
    const run = arenaRun(await base(), {});
    const state: DndState = {
      ...fight(hero(run), monster("a")),
      difficulty: "story",
    };
    const ended = applyDndEvent(state, dndEvent(`${NS}:combatEnded`, {}));
    expect(ended.difficulty).toBe("story");
  });
});

describe("spell numbers on the bearer", () => {
  const minute = { minutes: 1 };
  const added = (events: readonly SystemEvent[]) =>
    events.filter((event) => event.kind === `${NS}:effectAdded`);

  it("takes a Bane die off attack rolls", async () => {
    const run = arenaRun(await base(), {});
    const target = {
      ...monster("a"),
      activeEffects: [
        {
          sourceId: "spell:bane",
          casterId: PLAYER_ACTOR,
          ends: "concentration" as const,
          modifier: {
            kind: "bonus" as const,
            to: "attacks" as const,
            amount: { dice: "1d4" },
            subtract: true,
          },
        },
      ],
    };
    const state = fight(hero(run), target);
    expect(rollBonus(target, "attacks", contextOf(run, state, HIGH))).toBe(-4);
    expect(rollBonus(target, "saves", contextOf(run, state, HIGH))).toBe(0);
  });

  it("stuns only a target at or under the Hit Point limit, with a save at the end of its turns", async () => {
    const run = arenaRun(await base(), {});
    const stun = {
      kind: "applyCondition" as const,
      condition: "stunned" as const,
      duration: { text: "Special" },
      repeatSave: false,
      endsOnDamage: false,
      hpAtMost: 150,
      endSave: { ability: "con" as const, dc: { base: 15, add: [] } },
    };
    const caster = hero(run);
    const weak = monster("a", "srd52:monster/dummy", 150);
    const strong = monster("b", "srd52:monster/dummy", 151);
    const context = contextOf(run, fight(caster, weak, strong), LOW);
    const [stunned] = added(
      leafEvents([stun], "spell:pws", caster, weak, context),
    );
    expect(
      stunned && "payload" in stunned && stunned.payload.effect,
    ).toMatchObject({
      modifier: { kind: "condition", condition: "stunned" },
      repeatSave: { ability: "con", dc: 15 },
    });
    expect(leafEvents([stun], "spell:pws", caster, strong, context)).toEqual(
      [],
    );
  });

  it("raises Speed and the Hit Point maximum, and heals into the raised maximum", async () => {
    const run = arenaRun(await base(), {});
    const start = hero(run);
    const max = deriveStats(start, run).maxHp;
    const full = { ...start, hp: max };
    const speed = deriveStats(full, run).speed;
    const state = fight(full, monster("a"));
    const events = leafEvents(
      [
        {
          kind: "modifier",
          modifier: {
            kind: "bonus",
            to: "maxHp",
            amount: { bonus: { base: 5, add: [] } },
          },
          duration: minute,
        },
        {
          kind: "modifier",
          modifier: {
            kind: "bonus",
            to: "speed",
            amount: { bonus: { base: 10, add: [] } },
          },
          duration: minute,
        },
        { kind: "heal", amount: { bonus: { base: 5, add: [] } } },
      ],
      "spell:aid",
      full,
      full,
      contextOf(run, state, LOW),
    );
    const after = actor(events.reduce(applyDndEvent, state), PLAYER_ACTOR);
    expect(deriveStats(after, run).maxHp).toBe(max + 5);
    expect(deriveStats(after, run).speed).toBe(speed + 10);
    expect(after.hp).toBe(max + 5);
  });
});

describe("ending, hiding and reshaping spells", () => {
  const gridded = (state: DndState): DndState =>
    state.combat
      ? {
          ...state,
          combat: { ...state.combat, grid: { width: 10, height: 10 } },
        }
      : state;
  const effect = (
    sourceId: string,
    modifier: Actor["activeEffects"][number]["modifier"],
    ends: Actor["activeEffects"][number]["ends"] = "spellDuration",
  ): Actor["activeEffects"][number] => ({
    sourceId,
    casterId: PLAYER_ACTOR,
    modifier,
    ends,
  });
  const condition = (name: "paralyzed" | "poisoned") =>
    effect("monster:0", { kind: "condition", condition: name });

  it("cures the worst of the conditions it names, and nothing when there is none", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run);
    const sick = {
      ...monster("a"),
      side: "party" as const,
      activeEffects: [condition("poisoned"), condition("paralyzed")],
    };
    const context = contextOf(run, fight(caster, sick), LOW);
    const cure = {
      kind: "cure" as const,
      conditions: ["blinded", "paralyzed", "poisoned"] as const,
    };
    expect(
      leafEvents(
        [{ ...cure, conditions: [...cure.conditions] }],
        "spell:x",
        caster,
        sick,
        context,
      ),
    ).toEqual([
      dndEvent(`${NS}:conditionRemoved`, {
        actor: "a",
        condition: "paralyzed",
      }),
    ]);
    expect(
      leafEvents(
        [{ kind: "cure", conditions: ["blinded"] }],
        "spell:x",
        caster,
        sick,
        context,
      ),
    ).toEqual([]);
  });

  it("dispels spells up to its level: a held one ends its caster's Concentration", async () => {
    const run = arenaRun(await base(), {});
    const bless = `spell:${spell("bless")}`;
    const caster = { ...hero(run), concentratingOn: bless };
    const target = {
      ...monster("a"),
      activeEffects: [
        effect(
          bless,
          { kind: "bonus", to: "attacks", amount: { dice: "1d4" } },
          "concentration",
        ),
        effect(`spell:${spell("hold-monster")}`, {
          kind: "condition",
          condition: "paralyzed",
        }),
        effect(`spell:${spell("hold-person")}`, {
          kind: "condition",
          condition: "paralyzed",
        }),
      ],
    };
    const events = leafEvents(
      [{ kind: "dispel", maxLevel: 3 }],
      "spell:dispel",
      caster,
      target,
      contextOf(run, fight(caster, target), LOW),
    );
    expect(events).toEqual([
      dndEvent(`${NS}:concentrationEnded`, { actor: PLAYER_ACTOR }),
      dndEvent(`${NS}:effectEnded`, {
        actor: "a",
        sourceId: `spell:${spell("hold-person")}`,
        casterId: PLAYER_ACTOR,
      }),
    ]);
  });

  it("leaves a spell cast with a higher slot to a higher dispel", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run);
    const held = {
      ...monster("a"),
      activeEffects: [
        {
          ...effect(`spell:${spell("hold-person")}`, {
            kind: "condition",
            condition: "paralyzed",
          }),
          level: 4,
        },
      ],
    };
    const context = contextOf(run, fight(caster, held), LOW);
    const dispel = (maxLevel: number) =>
      leafEvents(
        [{ kind: "dispel", maxLevel }],
        "spell:d",
        caster,
        held,
        context,
      );
    expect(dispel(3)).toEqual([]);
    expect(dispel(4)).toHaveLength(1);
  });

  it("lights its area, and darkness cast over it snuffs a low-level light", async () => {
    const run = arenaRun(await base(), {
      "srd52:spell/test-darkness": {
        id: "srd52:spell/test-darkness",
        name: "Test Darkness",
        level: 2,
        school: "evocation",
        classes: [],
        castingTime: "Action",
        range: "60 feet",
        components: "V",
        duration: { concentration: true, minutes: 10 },
        text: "Dark.",
        automation: "full",
        activation: {
          cost: ["action"],
          targeting: {
            area: { shape: "sphere", radius: 15 },
            range: 60,
            side: "enemy",
          },
          resolution: {
            kind: "automatic",
            damage: [],
            effects: [
              {
                kind: "zone",
                zone: "darkness",
                radius: 15,
                duration: { concentration: true, minutes: 10 },
              },
            ],
          },
        },
      },
    });
    const lamp = {
      ...hero(run),
      position: { x: 0, y: 0 },
      activeEffects: [
        {
          ...effect("spell:light", {
            kind: "zone",
            zone: "light",
            at: { x: 0, y: 0 },
            radius: 20,
          }),
          level: 1,
        },
      ],
    };
    const dark = { ...monster("a"), position: { x: 8, y: 0 } };
    const state = gridded(fight(lamp, dark));
    const night: DndState = state.combat
      ? {
          ...state,
          combat: {
            ...state.combat,
            terrain: {
              difficult: [],
              half: [],
              threeQuarters: [],
              dim: [],
              dark: [],
              light: "dark",
            },
          },
        }
      : state;
    expect(lightAt({ x: 2, y: 2 }, night)).toBe("bright");
    expect(lightAt({ x: 9, y: 9 }, night)).toBe("dark");
    const glow = effect("spell:dancing-lights", {
      kind: "zone",
      zone: "dim",
      at: { x: 9, y: 9 },
      radius: 10,
    });
    const glowing: DndState = {
      ...night,
      actors: {
        ...night.actors,
        a: { ...dark, activeEffects: [glow] },
      },
    };
    expect(lightAt({ x: 9, y: 9 }, glowing)).toBe("dim");
    const { activation } = SpellSchema.parse(
      run.content("srd52:spell/test-darkness"),
    );
    if (!activation) throw new Error("No activation");
    const result = resolveAction(
      {
        id: "spell:srd52:spell/test-darkness",
        name: "Test Darkness",
        activation,
        spellLevel: 2,
      },
      dark,
      [],
      contextOf(run, night, LOW),
      undefined,
      false,
      { x: 4, y: 0 },
    );
    expect(result.events).toContainEqual(
      dndEvent(`${NS}:effectEnded`, {
        actor: PLAYER_ACTOR,
        sourceId: "spell:light",
        casterId: PLAYER_ACTOR,
      }),
    );
  });

  it("hides creatures in darkness from those without Blindsight or Truesight, both ways", async () => {
    const run = arenaRun(await base(), {});
    const caster = {
      ...hero(run),
      position: { x: 0, y: 0 },
      activeEffects: [
        effect(
          "spell:darkness",
          { kind: "zone", zone: "darkness", at: { x: 5, y: 0 }, radius: 5 },
          "concentration",
        ),
      ],
    };
    const inside = { ...monster("a"), position: { x: 5, y: 0 } };
    const state = gridded(fight(caster, inside));
    expect(seeing(caster, inside.position, state, run)).toBe("none");
    expect(seeing(inside, caster.position, state, run)).toBe("none");
    const away = { ...inside, position: { x: 9, y: 9 } };
    expect(seeing(caster, away.position, state, run)).toBe("clear");
  });

  it("makes thorns difficult and hurts for each square walked in them", async () => {
    const run = arenaRun(await base(), {});
    const thorns = {
      ...hero(run),
      position: { x: 0, y: 0 },
      activeEffects: [
        effect(
          "spell:spike-growth",
          {
            kind: "zone",
            zone: "thorns",
            at: { x: 3, y: 3 },
            radius: 5,
            damage: [{ amount: { dice: "2d4" }, type: "piercing" }],
          },
          "concentration",
        ),
      ],
    };
    const state = gridded(fight(thorns));
    expect(thornKeys(state)).toHaveLength(9);
    expect(
      thornHits(
        [
          { x: 1, y: 1 },
          { x: 2, y: 2 },
          { x: 3, y: 3 },
        ],
        state,
      ),
    ).toHaveLength(2);
  });

  it("sees an invisible creature only with See Invisibility", async () => {
    const run = arenaRun(await base(), {});
    const unseen = {
      ...monster("a"),
      activeEffects: [
        effect("spell:invisibility", {
          kind: "condition",
          condition: "invisible",
        }),
      ],
    };
    const viewer = hero(run);
    expect(invisibleTo(unseen, viewer)).toBe(true);
    const seer = {
      ...viewer,
      activeEffects: [effect("spell:see", { kind: "seeInvisible" })],
    };
    expect(invisibleTo(unseen, seer)).toBe(false);
  });

  it("limits Disadvantage to the attacker types named, and a bonus to one skill", async () => {
    const run = arenaRun(await base(), {});
    const warded = {
      ...hero(run),
      activeEffects: [
        effect("spell:pfeg", {
          kind: "disadvantage",
          on: "attacksAgainst",
          attackers: ["fiend"],
        }),
        effect("spell:pwt", {
          kind: "bonus",
          to: "checks",
          amount: { bonus: { base: 10, add: [] } },
          skill: "stealth",
        }),
      ],
    };
    const stats = deriveStats(warded, run);
    const flag = (type: string): boolean =>
      hasFlag(warded, "disadvantage", "attacksAgainst", stats, undefined, type);
    expect(flag("fiend")).toBe(true);
    expect(flag("humanoid")).toBe(false);
    const context = contextOf(run, fight(warded), LOW);
    expect(rollBonus(warded, "checks", context, "stealth")).toBe(10);
    expect(rollBonus(warded, "checks", context, "athletics")).toBe(0);
  });

  it("turns a foe into the weakest Beast, until its borrowed Hit Points run out", async () => {
    const run = onlyTestMonsters(
      arenaRun(await base(), {
        "srd52:monster/test-rat": dummy("srd52:monster/test-rat", {
          name: "Test Rat",
          hp: 3,
          creatureType: "beast",
          text: "CR 0 (XP 10; PB +2)",
        }),
      }),
    );
    const caster = hero(run);
    const target: Actor = {
      ...hero(run, { id: "b" }),
      side: "enemy",
      concentratingOn: "spell:x",
    };
    const state = fight(caster, target);
    const events = leafEvents(
      [
        {
          kind: "polymorph",
          duration: { concentration: true, minutes: 60 },
          tempHp: true,
        },
      ],
      "spell:polymorph",
      caster,
      target,
      contextOf(run, state, LOW),
    );
    const shaped = actor(events.reduce(applyDndEvent, state), "b");
    expect(shaped.tempHp).toBe(3);
    expect(target.concentratingOn).not.toBeNull();
    expect(shaped.concentratingOn).toBeNull();
    const stats = deriveStats(shaped, run);
    expect(stats.actions.map((item) => item.name)).toEqual(["Club"]);
    expect(stats.creatureType).toBe(deriveStats(target, run).creatureType);
    expect(stats.maxHp).toBe(deriveStats(target, run).maxHp);
    const after = applyDndEvent(
      { ...state, actors: { ...state.actors, b: shaped } },
      dndEvent(`${NS}:damaged`, {
        actor: "b",
        amount: 5,
        type: "slashing",
        critical: false,
        massive: false,
      }),
    );
    const back = actor(after, "b");
    expect(back.tempHp).toBe(0);
    expect(back.hp).toBe(target.hp - 2);
    expect(back.activeEffects).toEqual([]);
  });
});

// Forms are picked from every monster loaded; these tests pick among their own made-up ones, not the SRD's bestiary.
const onlyTestMonsters = (run: RunContext): RunContext => ({
  ...run,
  contentIds: () =>
    run
      .contentIds()
      .filter(
        (id) => !id.startsWith("srd52:monster/") || id.includes("/test-"),
      ),
});

describe("choosing a form", () => {
  const blocks = {
    "srd52:monster/test-bear": dummy("srd52:monster/test-bear", {
      name: "Test Bear",
      size: "large",
      creatureType: "beast",
      hp: 30,
      text: "CR 2 (XP 450; PB +2)",
    }),
    "srd52:monster/test-whale": dummy("srd52:monster/test-whale", {
      name: "Test Whale",
      size: "gargantuan",
      creatureType: "beast",
      hp: 90,
      text: "CR 3 (XP 700; PB +2)",
    }),
    "srd52:monster/test-dragon": dummy("srd52:monster/test-dragon", {
      name: "Test Dragon",
      size: "huge",
      creatureType: "dragon",
      hp: 120,
      text: "CR 8 (XP 3,900; PB +3)",
    }),
    "srd52:monster/test-golem": dummy("srd52:monster/test-golem", {
      name: "Test Golem",
      creatureType: "construct",
      hp: 150,
      text: "CR 9 (XP 5,000; PB +4)",
    }),
  };
  const shapechange = (effect: Record<string, unknown>) => ({
    id: "spell:test-shapechange",
    name: "Shapechange",
    spellLevel: 9,
    activation: ActivationSchema.parse({
      cost: ["action"],
      targeting: { self: true },
      resolution: {
        kind: "automatic",
        effects: [
          {
            kind: "polymorph",
            duration: { concentration: true, minutes: 60 },
            ...effect,
          },
        ],
      },
    }),
  });

  it("lets a caster pick its own form, the strongest first, and keep its mind and spells", async () => {
    const run = onlyTestMonsters(arenaRun(await base(), blocks));
    const caster = hero(run, { spells: ["magic-missile"], level: 9 });
    const state = fight(caster, monster("a"));
    const cast = resolveAction(
      shapechange({
        forms: { except: ["construct", "undead"] },
        keep: ["mind", "spells"],
      }),
      caster,
      [caster],
      contextOf(run, state, LOW),
    );
    const started = (cast.events ?? []).reduce(applyDndEvent, state);
    const chosen = settle(run, started, cast.frames ?? [], LOW);
    const [decision] = chosen.decisions;
    expect(decision?.id).toBe(`${NS}:form:${PLAYER_ACTOR}`);
    const crs = (decision?.options ?? []).map(({ label }) =>
      Number(/CR ([\d/]+)/.exec(label)?.[1]?.split("/")[0]),
    );
    expect(crs).toEqual([...crs].sort((a, b) => b - a));
    expect(decision?.options[0]?.id).toBe("srd52:monster/test-dragon");
    const formed = actor(chosen.state, PLAYER_ACTOR);
    expect(formed.concentratingOn).toBe("spell:test-shapechange");
    expect(formed.tempHp).toBeGreaterThan(0);
    const stats = deriveStats(formed, run);
    expect(stats.abilities.int).toBe(deriveStats(caster, run).abilities.int);
    expect(stats.actions.map(({ id }) => id)).toContain(
      `spell:${spell("magic-missile")}`,
    );
  });

  it("gives an ally a form within the spell's own limits", async () => {
    const run = onlyTestMonsters(arenaRun(await base(), blocks));
    const caster = hero(run);
    const friend = hero(run, { id: "b" });
    const state = fight(caster, friend, monster("a"));
    const animal = shapechange({
      forms: { types: ["beast"], maxCr: 4, maxSize: "large" },
      keep: ["mind"],
    });
    const cast = resolveAction(
      animal,
      caster,
      [friend],
      contextOf(run, state, LOW),
    );
    const chosen = settle(run, state, cast.frames ?? [], LOW);
    const formed = actor(chosen.state, "b");
    const stats = deriveStats(formed, run);
    expect(stats.creatureType).toBe(deriveStats(friend, run).creatureType);
    expect(stats.actions.some(({ spellLevel }) => spellLevel !== null)).toBe(
      false,
    );
    const form = formed.activeEffects.find(
      ({ modifier }) => modifier.kind === "form",
    );
    const id = form?.modifier.kind === "form" ? form.modifier.monster : "";
    expect(id).toBe("srd52:monster/test-bear");
  });
});

describe("a spell's lasting action", () => {
  it("lets the caster attack with a Flame Blade only while concentrating on it", async () => {
    const run = arenaRun(await base(), {
      [spell("test-blade")]: {
        id: spell("test-blade"),
        name: "Test Blade",
        level: 2,
        school: "evocation",
        classes: [],
        castingTime: "Bonus Action",
        range: "Self",
        components: "V, S",
        duration: { concentration: true, minutes: 10 },
        text: "A blade.",
        automation: "full",
        activation: {
          cost: ["bonusAction", "slot"],
          targeting: { self: true },
          resolution: { kind: "automatic" },
        },
        lasting: {
          cost: ["action"],
          targeting: { creatures: 1, range: 5, side: "enemy" },
          resolution: {
            kind: "attack",
            attack: { type: "spell" },
            damage: [{ amount: { dice: "3d6" }, type: "fire" }],
          },
        },
      },
    });
    const caster = hero(run, { spells: ["test-blade"], level: 3 });
    const ids = (item: Actor) =>
      deriveStats(item, run).actions.map(({ id }) => id);
    expect(ids(caster)).toContain(`spell:${spell("test-blade")}`);
    expect(ids(caster)).not.toContain(`lasting:${spell("test-blade")}`);
    const cast = settle(
      run,
      fight(caster, monster("a")),
      [act(PLAYER_ACTOR, `spell:${spell("test-blade")}|${PLAYER_ACTOR}`)],
      LOW,
    );
    const holding = actor(cast.state, PLAYER_ACTOR);
    expect(holding.concentratingOn).toBe(`spell:${spell("test-blade")}`);
    expect(ids(holding)).toContain(`lasting:${spell("test-blade")}`);
  });
});

describe("counterspell", () => {
  const missile = `spell:${spell("magic-missile")}`;
  const counterer = (id: string): Actor =>
    monster(id, "srd52:monster/counterer");
  const counterRun = async (): Promise<RunContext> =>
    arenaRun(await base(), {
      "srd52:monster/counterer": dummy("srd52:monster/counterer", {
        actions: [
          {
            name: "Counterspell",
            activation: {
              cost: ["reaction"],
              trigger: { spellCast: true },
              targeting: { creatures: 1, range: 60, side: "enemy" },
              resolution: {
                kind: "save",
                ability: "con",
                dc: { base: 30, add: [] },
                onFail: [{ kind: "counter" }],
              },
            },
          },
        ],
      }),
    });

  it("stops a spell on a failed save: its action is spent, its slot isn't", async () => {
    const run = await counterRun();
    const state = fight(
      hero(run, { spells: ["magic-missile"] }),
      counterer("a"),
    );
    const cast = settle(run, state, [act(PLAYER_ACTOR, `${missile}|a`)], LOW);
    expect(cast.decisions.map((item) => item.id)).toContain(`${NS}:reaction:a`);
    expect(damageOf(cast.events, "a")).toEqual([]);
    expect(actor(cast.state, PLAYER_ACTOR).resourcesSpent).toEqual({});
    expect(cast.events).toContainEqual(
      dndEvent(`${NS}:budgetSpent`, { actor: PLAYER_ACTOR, kind: "action" }),
    );
    expect(cast.events).toContainEqual(
      dndEvent(`${NS}:budgetSpent`, { actor: "a", kind: "reaction" }),
    );
  });

  it("lets the spell through when declined, and lets a cantrip through first", async () => {
    const run = await counterRun();
    const state = fight(
      hero(run, { spells: ["magic-missile", "fire-bolt"] }),
      counterer("a"),
    );
    const declined = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `${missile}|a`)],
      LOW,
      (decision) =>
        decision.id.includes(":reaction:")
          ? "decline"
          : (decision.options[0]?.id ?? ""),
    );
    expect(damageOf(declined.events, "a")).toEqual([2, 2, 2]);
    const bolt = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("fire-bolt")}|a`)],
      HIGH,
    );
    expect(bolt.decisions[0]?.options[0]?.id).toBe("decline");
    expect(kinds(bolt.events)).not.toContain(`${NS}:saveRolled`);
  });
});

describe("a Charge", () => {
  it("adds half the Speed as a Bonus Action Dash", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/charger": dummy("srd52:monster/charger", {
        speed: 30,
        passives: [{ kind: "bonusTactics", tactics: ["dash"], half: true }],
      }),
    });
    const troll = {
      ...monster("t", "srd52:monster/charger"),
      position: { x: 0, y: 0 },
    };
    const start = fight(troll, { ...hero(run), position: { x: 9, y: 0 } });
    const state: DndState = start.combat
      ? {
          ...start,
          combat: { ...start.combat, grid: { width: 10, height: 10 } },
        }
      : start;
    const turn = withTactics(nextDndDecision(state, run), state, run);
    expect(turn?.options.map((option) => option.label)).toContain(
      "Dash as a Bonus Action (15 ft more this turn)",
    );
    const dashed = settle(run, state, [act("t", BONUS_DASH)], LOW, () => STAY);
    const charged = actor(dashed.state, "t");
    expect(speedOf(charged, deriveStats(charged, run))).toBe(45);
  });
});

describe("smites and attack-spell riders", () => {
  const sword = "weapon:srd52:item/longsword";
  // The d20 lands on 15, a hit that isn't critical, and every other die rolls its highest.
  const MID: Dice = {
    below: () => 0,
    roll: (sides) => (sides === 20 ? 15 : sides),
  };
  // Saves fail on a 1 while damage dice roll their highest.
  const FAIL_HIGH: Dice = {
    below: () => 0,
    roll: (sides) => (sides === 20 ? 1 : sides),
  };
  const cast = (slug: string, target: string): Frame =>
    act(PLAYER_ACTOR, `spell:${spell(slug)}|${target}`);
  const smite = (slug: string, target: string, critical = false): Frame => ({
    kind: `${NS}:smite`,
    payload: {
      attacker: PLAYER_ACTOR,
      actionId: sword,
      target,
      critical,
      answer: `spell:${spell(slug)}|${target}`,
    },
  });
  const onGrid = (...placed: readonly [Actor, number, number][]): DndState => {
    const state = fight(
      ...placed.map(([item, x, y]) => ({ ...item, position: { x, y } })),
    );
    return state.combat
      ? {
          ...state,
          combat: { ...state.combat, grid: { width: 14, height: 14 } },
        }
      : state;
  };
  const typesOf = (events: readonly SystemEvent[], id: string): string[] =>
    events.flatMap((event) =>
      event.kind === `${NS}:damaged` &&
      "payload" in event &&
      event.payload.actor === id
        ? [String(event.payload.type)]
        : [],
    );
  // A test spell made from a printed one, with its own activation.
  const variant = (
    from: RunContext,
    slug: string,
    copy: string,
    activation: unknown,
  ): Record<string, unknown> => ({
    [spell(slug)]: {
      ...SpellSchema.parse(from.content(spell(copy))),
      id: spell(slug),
      name: slug,
      activation,
    },
  });
  const DC = { base: 0, add: [{ kind: "spellSaveDc" }] };
  // The state as the caster's turn ends, before the next creature's turn starts and resets what it spent.
  const asTurnEnds = (start: DndState, events: readonly SystemEvent[]) => {
    const ended = events.findIndex(
      (event) => event.kind === `${NS}:turnAdvanced`,
    );
    return events
      .slice(0, ended < 0 ? undefined : ended)
      .reduce(applyDndEvent, start);
  };

  it("bursts Ice Knife round its target hit or miss, the caster's side too", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      [hero(run, { spells: ["ice-knife"] }), 0, 0],
      [monster("a"), 4, 0],
      [monster("b"), 5, 0],
      [hero(run, { id: "ally" }), 4, 1],
      [monster("far"), 8, 0],
    );
    // A natural 1 misses, and every save fails: 2d6 at their lowest.
    const missed = settle(run, state, [cast("ice-knife", "a")], LOW);
    expect(damageOf(missed.events, "a")).toEqual([2]);
    expect(damageOf(missed.events, "b")).toEqual([2]);
    expect(damageOf(missed.events, "ally")).toEqual([2]);
    expect(damageOf(missed.events, "far")).toEqual([]);
    expect(damageOf(missed.events, PLAYER_ACTOR)).toEqual([]);
    // A hit deals its 1d10 Piercing before the burst, whose saves of 15 succeed here.
    const struck = settle(run, state, [cast("ice-knife", "a")], MID);
    expect(typesOf(struck.events, "a")).toEqual(["piercing"]);
    expect(
      kinds(struck.events).filter((kind) => kind === `${NS}:saveRolled`),
    ).toHaveLength(3);
  });

  it("splashes half of Acid Arrow's damage on a miss, with no acid later", async () => {
    const run = arenaRun(await base(), {});
    const state = fight(hero(run, { spells: ["acid-arrow"] }), monster("a"));
    const missed = settle(run, state, [cast("acid-arrow", "a")], LOW);
    expect(damageOf(missed.events, "a")).toEqual([2]); // half of 4d4 at 1 each
    expect(actor(missed.state, "a").activeEffects).toEqual([]);
    const struck = settle(run, state, [cast("acid-arrow", "a")], MID);
    expect(damageOf(struck.events, "a")).toEqual([16]);
    expect(actor(struck.state, "a").activeEffects).toHaveLength(1);
  });

  it("deals the orb's type its target resists least", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/acid-proof": dummy("srd52:monster/acid-proof", {
        passives: [
          {
            kind: "modifier",
            modifier: { kind: "resistance", damage: "acid" },
          },
        ],
      }),
    });
    const state = fight(
      hero(run, { spells: ["chromatic-orb", "sorcerous-burst"] }),
      monster("a", "srd52:monster/acid-proof"),
    );
    const orb = settle(run, state, [cast("chromatic-orb", "a")], MID);
    expect(typesOf(orb.events, "a")).toEqual(["cold"]);
    expect(damageOf(orb.events, "a")).toEqual([24]);
    const burst = settle(run, state, [cast("sorcerous-burst", "a")], MID);
    expect(typesOf(burst.events, "a")).toEqual(["cold"]);
  });

  it("adds Divine Smite's die against an Undead, and doubles it on a critical", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/dead": dummy("srd52:monster/dead", {
        creatureType: "undead",
      }),
    });
    const smiter = hero(run, { spells: ["divine-smite"] });
    const living = settle(
      run,
      fight(smiter, monster("a")),
      [smite("divine-smite", "a")],
      HIGH,
    );
    expect(damageOf(living.events, "a")).toEqual([16]);
    const dead = fight(smiter, monster("a", "srd52:monster/dead"));
    expect(
      damageOf(settle(run, dead, [smite("divine-smite", "a")], HIGH).events),
    ).toEqual([16, 8]);
    expect(
      damageOf(
        settle(run, dead, [smite("divine-smite", "a", true)], HIGH).events,
      ),
    ).toEqual([32, 16]);
  });

  it("doubles a smite's dice on a critical when it also asks for a save, as Thunderous Smite's push and fall", async () => {
    const base_ = await base();
    const run = arenaRun(
      base_,
      variant(base_, "thunder-smite", "divine-smite", {
        cost: ["bonusAction", "slot"],
        trigger: { afterHit: "meleeWeapon" },
        targeting: { creatures: 1, range: 5, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "str",
          dc: DC,
          damage: [{ amount: { dice: "2d6" }, type: "thunder" }],
          onSuccessDamage: "full",
          onFail: [
            { kind: "forcedMove", feet: 10, direction: "away" },
            {
              kind: "applyCondition",
              condition: "prone",
              duration: "instantaneous",
            },
          ],
        },
      }),
    );
    const state = onGrid(
      [hero(run, { spells: ["thunder-smite"] }), 0, 0],
      [monster("a"), 1, 0],
    );
    const result = settle(
      run,
      state,
      [smite("thunder-smite", "a", true)],
      FAIL_HIGH,
    );
    expect(damageOf(result.events, "a")).toEqual([24]);
    expect(actor(result.state, "a").position).toEqual({ x: 3, y: 0 });
    expect(hasCondition(actor(result.state, "a"), "prone")).toBe(true);
  });

  it("banishes only a target the smite leaves at 50 Hit Points or fewer", async () => {
    const base_ = await base();
    const run = arenaRun(
      base_,
      variant(base_, "banish-smite", "divine-smite", {
        cost: ["bonusAction", "slot"],
        trigger: { afterHit: "meleeWeapon" },
        targeting: { creatures: 1, range: 5, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "cha",
          dc: DC,
          hpAtMost: 50,
          damage: [{ amount: { dice: "5d10" }, type: "force" }],
          onSuccessDamage: "full",
          onFail: [
            {
              kind: "applyCondition",
              condition: "incapacitated",
              duration: { concentration: true, minutes: 1 },
            },
            {
              kind: "modifier",
              modifier: { kind: "sealed" },
              duration: { concentration: true, minutes: 1 },
            },
          ],
        },
      }),
    );
    const smiter = hero(run, { spells: ["banish-smite"] });
    const low = settle(
      run,
      fight(smiter, monster("a", "srd52:monster/dummy", 90)),
      [smite("banish-smite", "a")],
      FAIL_HIGH,
    );
    expect(damageOf(low.events, "a")).toEqual([50]);
    expect(hasCondition(actor(low.state, "a"), "incapacitated")).toBe(true);
    const sturdy = settle(
      run,
      fight(smiter, monster("a", "srd52:monster/dummy", 200)),
      [smite("banish-smite", "a")],
      FAIL_HIGH,
    );
    expect(damageOf(sturdy.events, "a")).toEqual([50]);
    expect(kinds(sturdy.events)).not.toContain(`${NS}:saveRolled`);
    expect(actor(sturdy.state, "a").activeEffects).toEqual([]);
  });

  it("fails Blight's save for a Plant, and gives a Construct Disadvantage against Shatter", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/shrub": dummy("srd52:monster/shrub", {
        creatureType: "plant",
      }),
      "srd52:monster/golem": dummy("srd52:monster/golem", {
        creatureType: "construct",
      }),
    });
    const caster = hero(run, { spells: ["blight", "shatter"] });
    // The save rolls a 20, so only the Plant takes all 8d8.
    const blight = (statBlock: string): number[] =>
      damageOf(
        settle(
          run,
          fight(caster, monster("a", statBlock)),
          [cast("blight", "a")],
          HIGH,
        ).events,
      );
    expect(blight("srd52:monster/shrub")).toEqual([64]);
    expect(blight("srd52:monster/dummy")).toEqual([32]);
    const d20s = (statBlock: string): number => {
      const counted = countingD20s(HIGH);
      settle(
        run,
        onGrid([caster, 0, 0], [monster("a", statBlock), 3, 0]),
        [act(PLAYER_ACTOR, `spell:${spell("shatter")}|@3,0`)],
        counted.dice,
      );
      return counted.d20s();
    };
    expect(d20s("srd52:monster/golem")).toBe(2);
    expect(d20s("srd52:monster/dummy")).toBe(1);
  });

  it("lets a Construct succeed on its own, as against Wardaway", async () => {
    const base_ = await base();
    const run = arenaRun(base_, {
      ...variant(base_, "ward", "starry-wisp", {
        cost: ["action"],
        targeting: { creatures: 1, range: 60, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "con",
          dc: DC,
          edges: [{ creatureTypes: ["construct"], roll: "succeed" }],
          damage: [{ amount: { dice: "2d4" }, type: "force" }],
          onSuccessDamage: "half",
        },
      }),
      "srd52:monster/golem": dummy("srd52:monster/golem", {
        creatureType: "construct",
      }),
    });
    const caster = hero(run, { spells: ["ward"] });
    const warded = (statBlock: string) =>
      settle(
        run,
        fight(caster, monster("a", statBlock)),
        [cast("ward", "a")],
        FAIL_HIGH,
      );
    const golem = warded("srd52:monster/golem");
    expect(damageOf(golem.events, "a")).toEqual([4]);
    expect(kinds(golem.events)).not.toContain(`${NS}:saveRolled`);
    expect(damageOf(warded("srd52:monster/dummy").events, "a")).toEqual([8]);
  });

  it("gives a Large creature Advantage against Ensnaring Strike", async () => {
    const run = arenaRun(await base(), {
      "srd52:monster/big": dummy("srd52:monster/big", { size: "large" }),
    });
    const d20s = (statBlock: string): number => {
      const counted = countingD20s(LOW);
      settle(
        run,
        fight(
          hero(run, { spells: ["ensnaring-strike"] }),
          monster("a", statBlock),
        ),
        [smite("ensnaring-strike", "a")],
        counted.dice,
      );
      return counted.d20s();
    };
    expect(d20s("srd52:monster/big")).toBe(2);
    expect(d20s("srd52:monster/dummy")).toBe(1);
  });

  it("slows with Ray of Frost, stops healing with Chill Touch, and stops Opportunity Attacks with Shocking Grasp", async () => {
    const run = arenaRun(await base(), {});
    const caster = hero(run, {
      spells: ["ray-of-frost", "chill-touch", "shocking-grasp"],
    });
    const state = onGrid([caster, 0, 0], [monster("a"), 1, 0]);
    const frozen = settle(run, state, [cast("ray-of-frost", "a")], MID);
    const slowed = actor(frozen.state, "a");
    expect(walkSpeed(slowed, deriveStats(slowed, run))).toBe(20);
    const chilled = settle(run, state, [cast("chill-touch", "a")], MID);
    expect(cannotHeal(actor(chilled.state, "a"))).toBe(true);
    const context = (from: DndState) => contextOf(run, from, MID);
    expect(
      provokers(caster, { x: 4, y: 0 }, state, context(state)).map(
        ({ foe }) => foe.id,
      ),
    ).toEqual(["a"]);
    const shocked = asTurnEnds(
      state,
      settle(run, state, [cast("shocking-grasp", "a")], MID).events,
    );
    expect(
      provokers(
        actor(shocked, PLAYER_ACTOR),
        { x: 4, y: 0 },
        shocked,
        context(shocked),
      ),
    ).toEqual([]);
  });

  it("drives a target that fails against Dissonant Whispers away with its Reaction", async () => {
    const run = arenaRun(await base(), {});
    const state = onGrid(
      [hero(run, { spells: ["dissonant-whispers"] }), 0, 0],
      [monster("a"), 2, 0],
    );
    const fled = settle(run, state, [cast("dissonant-whispers", "a")], LOW);
    const after = actor(asTurnEnds(state, fled.events), "a");
    expect(after.position).toEqual({ x: 8, y: 0 });
    expect(after.budget.reaction).toBe(false);
    const stood = settle(run, state, [cast("dissonant-whispers", "a")], HIGH);
    expect(actor(stood.state, "a").position).toEqual({ x: 2, y: 0 });
  });

  it("pulls a target no larger than Large toward the caster, as Thorn Whip", async () => {
    const base_ = await base();
    const run = arenaRun(base_, {
      ...variant(base_, "whip", "starry-wisp", {
        cost: ["action"],
        targeting: { creatures: 1, range: 30, side: "enemy" },
        resolution: {
          kind: "attack",
          attack: { type: "spell" },
          damage: [{ amount: { dice: "1d6" }, type: "piercing" }],
          onHit: [
            {
              kind: "forcedMove",
              feet: 10,
              direction: "toward",
              maxSize: "large",
            },
          ],
        },
      }),
      "srd52:monster/huge": dummy("srd52:monster/huge", { size: "huge" }),
    });
    const caster = hero(run, { spells: ["whip"] });
    const pulled = settle(
      run,
      onGrid([caster, 0, 0], [monster("a"), 4, 2]),
      [cast("whip", "a")],
      MID,
    );
    expect(actor(pulled.state, "a").position).toEqual({ x: 2, y: 0 });
    const held = settle(
      run,
      onGrid([caster, 0, 0], [monster("a", "srd52:monster/huge"), 4, 0]),
      [cast("whip", "a")],
      MID,
    );
    expect(actor(held.state, "a").position).toEqual({ x: 4, y: 0 });
  });

  it("rolls Toll the Dead's larger die against a hurt target", async () => {
    const base_ = await base();
    const run = arenaRun(
      base_,
      variant(base_, "toll", "starry-wisp", {
        cost: ["action"],
        targeting: { creatures: 1, range: 60, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "wis",
          dc: DC,
          damage: [{ amount: { dice: "1d8" }, type: "necrotic", hurtDie: 12 }],
        },
      }),
    );
    const caster = hero(run, { spells: ["toll"] });
    const full = settle(
      run,
      fight(caster, monster("a")),
      [cast("toll", "a")],
      FAIL_HIGH,
    );
    expect(damageOf(full.events, "a")).toEqual([8]);
    const hurt = settle(
      run,
      fight(caster, { ...monster("a"), hp: 400 }),
      [cast("toll", "a")],
      FAIL_HIGH,
    );
    expect(damageOf(hurt.events, "a")).toEqual([12]);
  });

  it("spends Mind Sliver's 1d4 off the next save only", async () => {
    const base_ = await base();
    const run = arenaRun(
      base_,
      variant(base_, "sliver", "starry-wisp", {
        cost: ["action"],
        targeting: { creatures: 1, range: 60, side: "enemy" },
        resolution: {
          kind: "save",
          ability: "int",
          dc: DC,
          damage: [{ amount: { dice: "1d6" }, type: "psychic" }],
          onFail: [
            {
              kind: "modifier",
              modifier: {
                kind: "bonus",
                to: "saves",
                amount: { dice: "1d4" },
                subtract: true,
                once: true,
              },
              duration: { until: "yourNextTurnEnd" },
            },
          ],
        },
      }),
    );
    const state = fight(hero(run, { spells: ["sliver"] }), monster("a"));
    const slivered = settle(run, state, [cast("sliver", "a")], LOW);
    const target = actor(slivered.state, "a");
    expect(target.activeEffects).toHaveLength(1);
    const context = contextOf(run, slivered.state, LOW);
    expect(rollBonus(target, "saves", context, undefined, "dex")).toBe(-1);
    const saved = rollSave(target, "dex", 10, context);
    expect(kinds(saved.events)).toContain(`${NS}:effectEnded`);
  });

  it("leaves the caster's side out of an area of creatures of its choice", async () => {
    const base_ = await base();
    const fireball = SpellSchema.parse(base_.content(spell("fireball")));
    const run = arenaRun(
      base_,
      variant(base_, "volley", "fireball", {
        ...fireball.activation,
        targeting: {
          area: { shape: "sphere", radius: 20 },
          range: 150,
          side: "enemy",
          choice: true,
        },
      }),
    );
    const caster = hero(run, { spells: ["volley", "fireball"] });
    const state = onGrid(
      [caster, 0, 0],
      [monster("a"), 6, 0],
      [hero(run, { id: "ally" }), 6, 1],
    );
    const chosen = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("volley")}|@6,0`)],
      LOW,
    );
    expect(damageOf(chosen.events, "a")).toHaveLength(1);
    expect(damageOf(chosen.events, "ally")).toEqual([]);
    const all = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("fireball")}|@6,0`)],
      LOW,
    );
    expect(damageOf(all.events, "ally")).toHaveLength(1);
  });

  it("ends Darkness in Sunburst's area", async () => {
    const base_ = await base();
    const fog = SpellSchema.parse(base_.content(spell("fog-cloud")));
    const run = arenaRun(
      base_,
      variant(base_, "darkness", "fog-cloud", {
        ...fog.activation,
        resolution: {
          kind: "automatic",
          effects: [
            {
              kind: "zone",
              zone: "darkness",
              radius: 15,
              duration: { concentration: true, minutes: 10 },
            },
          ],
        },
      }),
    );
    const caster = hero(run, { spells: ["darkness", "sunburst"], level: 15 });
    const state = onGrid([caster, 0, 0], [monster("a"), 8, 0]);
    const dark = settle(
      run,
      state,
      [act(PLAYER_ACTOR, `spell:${spell("darkness")}|@6,0`)],
      LOW,
    );
    expect(zonesOf(dark.state).map((zone) => zone.zone)).toEqual(["darkness"]);
    const lit = settle(
      run,
      {
        ...dark.state,
        actors: {
          ...dark.state.actors,
          [PLAYER_ACTOR]: {
            ...actor(dark.state, PLAYER_ACTOR),
            budget: { ...actor(dark.state, PLAYER_ACTOR).budget, action: true },
          },
        },
      },
      [act(PLAYER_ACTOR, `spell:${spell("sunburst")}|@8,0`)],
      LOW,
    );
    expect(zonesOf(lit.state)).toEqual([]);
    expect(hasCondition(actor(lit.state, "a"), "blinded")).toBe(true);
  });
});
