import { PLAYER_ACTOR, type Frame, type SystemEvent } from "#sdk";
import { describe, expect, it } from "vitest";
import { loadAdventure } from "../app/cli/load-adventure.ts";
import type { Dice } from "../engine/kernel/dice.ts";
import type { RunContext } from "../engine/run/turn.ts";
import type { Context } from "../plugins/systems/dnd5.5e/core/combat.ts";
import { resolveAction } from "../plugins/systems/dnd5.5e/core/combat/effects.ts";
import { nestedSave } from "../plugins/systems/dnd5.5e/core/combat/attack/hit-saves.ts";
import { PregenSchema } from "../plugins/systems/dnd5.5e/core/schemas.ts";
import {
  type Actor,
  type DndState,
  NS,
  applyDndEvent,
  dndEvent,
  freshActor,
  hasCondition,
} from "../plugins/systems/dnd5.5e/core/state.ts";
import {
  deriveStats,
  type KnownAction,
} from "../plugins/systems/dnd5.5e/core/stats.ts";

// "A creature that succeeds on the save is immune to this action for N hours": an `areaImmunity` modifier kept on a
// success, as a banshee's Horrify, a werewolf's curse or the Chilling Gaze of all yetis. Made-up stat blocks.

const HIGH: Dice = { below: () => 0, roll: (sides) => sides };
const LOW: Dice = { below: () => 0, roll: () => 1 };

const immunity = (hours: number, kin = false) => ({
  kind: "modifier",
  modifier: { kind: "areaImmunity", ...(kin ? { kin: true } : {}) },
  duration: { minutes: hours * 60 },
});
const frightened = {
  kind: "applyCondition",
  condition: "frightened",
  duration: { until: "itsNextTurnStart" },
};
const gaze = (kin: boolean) => ({
  name: "Gaze",
  activation: {
    cost: ["action"],
    targeting: { creatures: 1, range: 60, side: "enemy" },
    resolution: {
      kind: "save",
      ability: "wis",
      dc: { base: 10, add: [] },
      damage: [],
      onSuccessDamage: "none",
      onFail: [frightened],
      onSuccess: [immunity(24, kin)],
    },
  },
});
const bite = {
  name: "Bite",
  activation: {
    cost: ["action"],
    targeting: { creatures: 1, range: 5, side: "enemy" },
    resolution: {
      kind: "attack",
      attack: { type: "weapon", flatBonus: 4 },
      damage: [{ amount: { dice: "1d6" }, type: "piercing" }],
      onHitSave: {
        ability: "con",
        dc: { base: 10, add: [] },
        onFail: [frightened],
        onSuccess: [immunity(24)],
      },
    },
  },
};
const block = (id: string, actions: readonly object[]) => ({
  id: `test:monster/${id}`,
  name: id,
  ac: 10,
  hp: 500,
  speed: 30,
  abilities: { str: 10, dex: 10, con: 10, int: 10, wis: 10, cha: 10 },
  proficiency: 2,
  initiative: 0,
  actions,
});
const MONSTERS: Record<string, object> = {
  "test:monster/banshee": block("banshee", [gaze(false)]),
  "test:monster/yeti": block("yeti", [gaze(true)]),
  "test:monster/were": block("were", [bite]),
};

async function arena(): Promise<RunContext> {
  const base = (await loadAdventure("goblin-ambush")).run;
  return {
    ...base,
    content: (id) =>
      (MONSTERS[id] as ReturnType<RunContext["content"]>) ?? base.content(id),
    contentIds: () => [...base.contentIds(), ...Object.keys(MONSTERS)],
  };
}
function hero(run: RunContext): Actor {
  const pregen = PregenSchema.parse(run.content("srd52:pregen/wizard"));
  return {
    ...freshActor({
      id: PLAYER_ACTOR,
      name: "hero",
      side: "party",
      source: { kind: "character", build: pregen.build },
      hp: 100,
      inventory: [],
    }),
    position: { x: 0, y: 0 },
  };
}
function monster(id: string, statBlock: string, x: number): Actor {
  return {
    ...freshActor({
      id,
      name: id,
      side: "enemy",
      source: { kind: "monster", statBlockId: `test:monster/${statBlock}` },
      hp: 500,
      inventory: [],
    }),
    position: { x, y: 0 },
  };
}
function fight(...actors: readonly Actor[]): DndState {
  return {
    actors: Object.fromEntries(actors.map((actor) => [actor.id, actor])),
    combat: {
      encounter: "arena",
      order: actors.map(({ id }) => id),
      index: 0,
      round: 1,
      grid: { width: 12, height: 12 },
    },
  };
}
const contextOf = (run: RunContext, state: DndState, dice: Dice): Context => ({
  state,
  dice,
  content: run.content,
  contentIds: run.contentIds,
});
function settle(
  run: RunContext,
  start: DndState,
  events: readonly SystemEvent[],
  frames: readonly Frame[],
  dice: Dice,
): { readonly state: DndState; readonly events: readonly SystemEvent[] } {
  let state = events.reduce(applyDndEvent, start);
  const all = [...events];
  const stack = [...frames].reverse();
  for (let top = stack.pop(); top; top = stack.pop()) {
    const definition = run.system.frames[top.kind];
    if (!definition) throw new Error(`Unknown frame ${top.kind}`);
    const result = definition.run(top.payload, contextOf(run, state, dice));
    for (const event of result.events ?? []) {
      all.push(event);
      state = applyDndEvent(state, event);
    }
    stack.push(...[...(result.frames ?? [])].reverse());
  }
  return { state, events: all };
}
const actor = (state: DndState, id: string): Actor => {
  const found = state.actors[id];
  if (!found) throw new Error(`No actor ${id}`);
  return found;
};
const actionOf = (
  run: RunContext,
  state: DndState,
  id: string,
): KnownAction => {
  const found = deriveStats(
    actor(state, id),
    contextOf(run, state, LOW),
  ).actions.find(({ name }) => name === "Gaze" || name === "Bite");
  if (!found) throw new Error(`No action for ${id}`);
  return found;
};
function gazeAt(
  run: RunContext,
  state: DndState,
  from: string,
  dice: Dice,
): { readonly state: DndState; readonly events: readonly SystemEvent[] } {
  const result = resolveAction(
    actionOf(run, state, from),
    actor(state, from),
    [actor(state, PLAYER_ACTOR)],
    contextOf(run, state, dice),
  );
  return settle(run, state, result.events ?? [], result.frames ?? [], dice);
}
const saveRolls = (events: readonly SystemEvent[]): number =>
  events.filter(({ kind }) => kind === `${NS}:saveRolled`).length;

describe("immune to an action for hours after saving against it", () => {
  it("leaves a creature that saved against a banshee's gaze alone for 24 hours, then lets it be gazed at again", async () => {
    const run = await arena();
    const start = fight(hero(run), monster("banshee", "banshee", 3));
    const saved = gazeAt(run, start, "banshee", HIGH).state;
    const kept = actor(saved, PLAYER_ACTOR).activeEffects.find(
      ({ modifier }) => modifier.kind === "areaImmunity",
    );
    expect(kept).toMatchObject({ casterId: "banshee", lingers: 24 });
    const again = gazeAt(run, saved, "banshee", LOW);
    expect(saveRolls(again.events)).toBe(0);
    expect(hasCondition(actor(again.state, PLAYER_ACTOR), "frightened")).toBe(
      false,
    );
    const later = applyDndEvent(
      saved,
      dndEvent(`${NS}:timePassed`, { hours: 24 }),
    );
    const anew = gazeAt(run, later, "banshee", LOW);
    expect(hasCondition(actor(anew.state, PLAYER_ACTOR), "frightened")).toBe(
      true,
    );
  });

  it("is immune only to the one creature it saved against, without kin", async () => {
    const run = await arena();
    const start = fight(
      hero(run),
      monster("banshee", "banshee", 3),
      monster("other", "banshee", 4),
    );
    const saved = gazeAt(run, start, "banshee", HIGH).state;
    const other = gazeAt(run, saved, "other", LOW);
    expect(hasCondition(actor(other.state, PLAYER_ACTOR), "frightened")).toBe(
      true,
    );
  });

  it("is immune to every creature of the stat block with kin, as the Chilling Gaze of all yetis, but not to another kind", async () => {
    const run = await arena();
    const start = fight(
      hero(run),
      monster("yeti", "yeti", 3),
      monster("yeti2", "yeti", 4),
      monster("banshee", "banshee", 5),
    );
    const saved = gazeAt(run, start, "yeti", HIGH).state;
    const kin = gazeAt(run, saved, "yeti2", LOW);
    expect(saveRolls(kin.events)).toBe(0);
    const stranger = gazeAt(run, saved, "banshee", LOW);
    expect(
      hasCondition(actor(stranger.state, PLAYER_ACTOR), "frightened"),
    ).toBe(true);
  });

  it("keeps a kin immunity once the giver is gone, in a later fight against the same kind", async () => {
    const run = await arena();
    const start = fight(hero(run), monster("yeti", "yeti", 3));
    const saved = gazeAt(run, start, "yeti", HIGH).state;
    const others = Object.fromEntries(
      Object.entries(saved.actors).filter(([id]) => id !== "yeti"),
    );
    const later = fight(
      actor({ ...saved, actors: others }, PLAYER_ACTOR),
      monster("yeti2", "yeti", 4),
    );
    const again = gazeAt(run, later, "yeti2", LOW);
    expect(saveRolls(again.events)).toBe(0);
  });

  it("skips a hit's save against a creature that saved against it, as a werewolf's curse", async () => {
    const run = await arena();
    const start = fight(hero(run), monster("were", "were", 1));
    const action = actionOf(run, start, "were");
    if (action.activation.resolution.kind !== "attack") throw new Error();
    const { resolution } = action.activation;
    const first = nestedSave(
      resolution,
      action,
      actor(start, "were"),
      actor(start, PLAYER_ACTOR),
      contextOf(run, start, HIGH),
    );
    const saved = first.events.reduce(applyDndEvent, start);
    expect(
      actor(saved, PLAYER_ACTOR).activeEffects.some(
        ({ modifier }) => modifier.kind === "areaImmunity",
      ),
    ).toBe(true);
    const second = nestedSave(
      resolution,
      action,
      actor(saved, "were"),
      actor(saved, PLAYER_ACTOR),
      contextOf(run, saved, LOW),
    );
    expect(second.events).toEqual([]);
  });
});
