import { type Dice, PLAYER_ACTOR } from "#sdk";
import { healingStopped, placedFlag } from "./zones.ts";
import { castRoundsOf } from "./combat/casting.ts";
import {
  type Actor,
  cannotHeal,
  hasCondition,
  INCAPACITATING,
  familiarOwner,
  isDead,
  isDown,
  isStable,
} from "./state.ts";
import {
  attackBonus,
  damageResponses,
  deriveStats,
  evaluateFormula,
  immuneToCondition,
  type KnownAction,
  rollAmount,
  rollDiceNotation,
  saveBonus,
  type Stats,
  weaponFits,
  UNARMED_STRIKE,
} from "./stats.ts";
import { knownFoes } from "./fog.ts";
import {
  type Condition,
  type LeafEffect,
  type Modifier,
  type Resolution,
  SpellSchema,
} from "./schemas.ts";
import { tableOf } from "./combat/reactions.ts";
import { finalDamage } from "./rules.ts";
import type { Square } from "./grid.ts";
import { dodging, grappledAwayFrom, masteryOf } from "./tactics.ts";
import { grapplesOn } from "./combat/grapple.ts";
import { AIM_AREA, PICK } from "./targeting.ts";
import { ALL, ITEM_PREFIX, THROW_PREFIX } from "./combat/ids.ts";
import {
  poolHealing,
  commandedFamiliar,
  DAMAGE_TO_PARTY,
  damageToParty,
  resolveTargets,
} from "./combat/effects.ts";
import { cureFor, dispellable, spellLevelOf } from "./combat/dispel.ts";
import {
  blindedTo,
  difficultSquares,
  seesThrough,
  unseenInvisible,
} from "./sight.ts";
import { crossesDifficult, speedsOf, tremorsenseOf } from "./movement-modes.ts";
import { formOf, formsFor } from "./forms.ts";
import { legendOf } from "./legendary.ts";
import { summonedActors } from "./combat/summon.ts";
import { easeOf } from "./ease.ts";
import { nextHitDie, steadyShot, warded } from "./trait-rules.ts";
import {
  aimsFor,
  allies,
  enemies,
  attackRoutine,
  throwsLeft,
  canAfford,
  extraFits,
  type Context,
  exemptFrom,
  findAction,
  hasFlag,
  hasPassive,
  inReach,
  meleeReach,
  moveSquares,
  SIZES,
  sizeOf,
  reaches,
  slotLevelFor,
  targetCount,
  within5,
  pacified,
} from "./combat/queries.ts";

// What a party member's choices in a fight are worth, as a sensible player weighs them. Everything is in one
// unit, the damage a round one side takes off the other for the rest of the fight: hurting a foe is worth the
// share of its HP taken times what it deals a round, so the dangerous and the nearly dead go first; bringing an
// ally back gives its own damage back; an effect that lasts a round of the fight's few counts that share.
// Averages only, never the game's dice: companions' choices run on them, and a roll here would shift the game.

export const AVERAGE: Dice = {
  below: () => 0,
  roll: (sides: number) => (sides + 1) / 2,
};

// How much of a creature's threat each condition takes away while it lasts.
const CONDITION_WORTH: Readonly<Partial<Record<Condition, number>>> = {
  paralyzed: 1.2, // it loses its turns, and every hit on it in reach is a critical
  petrified: 1,
  stunned: 1,
  unconscious: 1,
  incapacitated: 0.9,
  restrained: 0.45,
  blinded: 0.4,
  charmed: 0.35,
  frightened: 0.35,
  poisoned: 0.25,
  prone: 0.15,
  grappled: 0.1,
};

const clamp = (value: number, low: number, high: number): number =>
  Math.min(high, Math.max(low, value));

const withEdge = (chance: number, edge: number): number =>
  edge > 0 ? 1 - (1 - chance) ** 2 : edge < 0 ? chance ** 2 : chance;

export interface Judge {
  readonly context: Context;
  readonly stats: (actor: Actor) => Stats;
  // The damage a round a creature deals the other side with its best action.
  readonly threat: (actor: Actor) => number;
  // The same, using only what costs nothing it can run out of: cantrips and weapons.
  readonly freeThreat: (actor: Actor) => number;
  // Rounds the fight is likely to last, 1 to 4.
  readonly horizon: number;
  // How dear a spell slot is: high in a fight the party is winning easily, near 0 in one it's losing.
  readonly slotPrice: number;
  // Rounds the party needs to win over rounds the foes need to drop it: above 1 it's losing.
  readonly pressure: number;
  // Taking the Dodge action instead.
  readonly dodgeWorth: (actor: Actor) => number;
  // What this much damage to a creature is worth to the judge's side.
  readonly damageWorth: (target: Actor, dealt: number) => number;
  readonly worth: (
    actor: Actor,
    actionId: string,
    targetId: string,
    slot: string | undefined,
  ) => number;
}

function cached<T>(make: (actor: Actor) => T): (actor: Actor) => T {
  const known = new Map<Actor, T>();
  return (actor) => {
    let value = known.get(actor);
    if (value === undefined) {
      value = make(actor);
      known.set(actor, value);
    }
    return value;
  };
}

const standing = (list: readonly Actor[]): Actor[] =>
  list.filter((item) => !isDown(item));

export function makeJudge(context: Context, side: Actor): Judge {
  const { state } = context;
  const partyShare = damageToParty(state);
  const stats = cached((actor) => deriveStats(actor, context));
  const responses = cached((actor) => damageResponses(actor, context));
  const masters = cached((actor) =>
    stats(actor).actions.some(
      (item) => masteryOf(actor, item.id, context) !== null,
    ),
  );

  // Advantage (1), Disadvantage (-1) or neither on an attack, as attack.ts rolls it, leaving out sight and
  // reactions. The fight's opening positions don't say who will stand where: a melee attack with 5-foot reach
  // is made from beside its target, and a pack's allies close in on the target too.
  const attackEdge = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
  ): number => {
    const own = stats(attacker);
    const reach = meleeReach(action);
    const close = within5(attacker, target) || (reach !== null && reach <= 5);
    const { resolution } = action.activation;
    const steady = steadyShot(
      own,
      action.id,
      resolution.kind === "attack" ? resolution.attack.type : "weapon",
    );
    // shortcut: any ally able to act counts as beside the target, as a pack closes in; a fight where the pack
    // hangs back is overrated.
    const packed =
      hasPassive(own, "packTactics") &&
      allies(state, attacker).some(
        (item) =>
          item.id !== attacker.id &&
          !isDown(item) &&
          !hasCondition(item, ...INCAPACITATING),
      );
    const crowded =
      reach === null &&
      !steady.inMelee &&
      knownFoes(state, attacker, context).some(
        (item) =>
          !isDown(item) &&
          !hasCondition(item, ...INCAPACITATING) &&
          within5(item, attacker),
      );
    const up =
      packed ||
      hasFlag(attacker, "advantage", "attacks", own) ||
      hasFlag(target, "advantage", "attacksAgainst", stats(target)) ||
      placedFlag(attacker, "advantage", "attacks", state, context) ||
      unseenInvisible(attacker, target, context) ||
      blindedTo(target, attacker, context) ||
      hasCondition(
        target,
        "paralyzed",
        "petrified",
        "restrained",
        "stunned",
        "unconscious",
      ) ||
      (hasCondition(target, "prone") && close) ||
      (hasPassive(own, "grappledAdvantage") &&
        grapplesOn(target).some(({ casterId }) => casterId === attacker.id));
    const down =
      crowded ||
      dodging(target, stats(target)) ||
      grappledAwayFrom(attacker, target) ||
      (hasCondition(target, "prone") && !close) ||
      hasFlag(attacker, "disadvantage", "attacks", own) ||
      hasFlag(
        target,
        "disadvantage",
        "attacksAgainst",
        stats(target),
        undefined,
        own.creatureType,
      ) ||
      placedFlag(attacker, "disadvantage", "attacks", state, context) ||
      hasCondition(attacker, "frightened", "poisoned", "prone", "restrained") ||
      blindedTo(attacker, target, context) ||
      unseenInvisible(target, attacker, context) ||
      warded(target, stats(target));
    return Number(up) - Number(down);
  };

  const hitChance = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
    resolution: Extract<Resolution, { kind: "attack" }>,
  ): number => {
    const need = stats(target).ac - attackBonus(resolution, stats(attacker));
    return withEdge(
      clamp((21 - need) / 20, 0.05, 0.95),
      attackEdge(attacker, target, action),
    );
  };

  const saveChance = (
    caster: Actor,
    target: Actor,
    action: KnownAction,
    resolution: Pick<
      Extract<Resolution, { kind: "save" }>,
      "ability" | "dc" | "advantage"
    >,
  ): number => {
    const targetStats = stats(target);
    const dc = evaluateFormula(resolution.dc, stats(caster));
    const chance = clamp(
      (21 + saveBonus(targetStats, resolution.ability) - dc) / 20,
      0,
      1,
    );
    const resists =
      resolution.advantage === true ||
      (action.spellLevel !== null &&
        hasPassive(targetStats, "magicResistance"));
    return resists ? 1 - (1 - chance) ** 2 : chance;
  };

  const averageDamage = (
    attacker: Actor,
    target: Actor,
    damage: readonly {
      amount: Parameters<typeof rollAmount>[0];
      type: Parameters<typeof finalDamage>[1];
    }[],
  ): number =>
    damage.reduce(
      (total, { amount, type }) =>
        total +
        finalDamage(
          rollAmount(amount, stats(attacker), AVERAGE),
          type,
          responses(target),
        ),
      0,
    );

  // Extra damage a hit carries from effects already in place: the attacker's Hunter's Mark on the target,
  // or its own Divine Favor or Rage.
  const riders = (
    attacker: Actor,
    target: Actor,
    resolution: Extract<Resolution, { kind: "attack" }>,
  ): number => {
    const weapon = resolution.attack.type === "weapon";
    const extra = [
      ...target.activeEffects.filter(
        ({ casterId, modifier }) =>
          casterId === attacker.id &&
          modifier.kind === "hitDamage" &&
          modifier.dealtBy === "caster",
      ),
      ...attacker.activeEffects.filter(
        ({ modifier }) =>
          modifier.kind === "hitDamage" && modifier.dealtBy === "bearer",
      ),
    ].flatMap(({ modifier }) =>
      modifier.kind === "hitDamage" && (weapon || !modifier.weaponOnly)
        ? [modifier.damage]
        : [],
    );
    const bonus = weapon
      ? attacker.activeEffects.reduce(
          (total, { modifier }) =>
            modifier.kind === "damageBonus"
              ? total + rollAmount(modifier.amount, stats(attacker), AVERAGE)
              : total,
          0,
        )
      : 0;
    return averageDamage(attacker, target, extra) + bonus;
  };

  // Dice a hit adds on its own terms, such as Sneak Attack, as attack.ts adds them.
  const extraDice = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
  ): number => {
    const edge = attackEdge(attacker, target, action);
    const own = stats(attacker);
    return own.passives.reduce(
      (total, passive, index) =>
        passive.kind === "extraDamage" &&
        !(
          passive.oncePerTurn &&
          attacker.usedThisTurn.includes(`extra:${String(index)}`)
        ) &&
        extraFits(
          passive,
          attacker,
          target,
          action,
          { advantage: edge > 0, disadvantage: edge < 0 },
          context,
        )
          ? total +
            (passive.dice ? rollDiceNotation(passive.dice, AVERAGE) : 0) +
            (passive.bonus ? evaluateFormula(passive.bonus, own) : 0)
          : total,
      0,
    );
  };

  // The save a hit brings, as a ghoul's claw: the chance the target makes it, or null when it never has to.
  const hitSave = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
  ): number | null => {
    const { resolution } = action.activation;
    const save =
      resolution.kind === "attack" ? resolution.onHitSave : undefined;
    if (!save || exemptFrom(save.exempt, target, stats(target))) return null;
    return saveChance(attacker, target, action, save);
  };

  // The damage that save adds, on average, once the attack has hit.
  const hitSaveDamage = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
  ): number => {
    const { resolution } = action.activation;
    const save =
      resolution.kind === "attack" ? resolution.onHitSave : undefined;
    const saved = hitSave(attacker, target, action);
    if (!save || saved === null) return 0;
    const dealt = averageDamage(attacker, target, save.damage);
    const kept =
      save.onSuccessDamage === "full"
        ? 1
        : save.onSuccessDamage === "half"
          ? 0.5
          : 0;
    return (1 - saved) * dealt + saved * kept * dealt;
  };

  // Average damage one use deals one target, before its HP caps it.
  // With `sure`, as if every attack hit and every save failed.
  const expectedDamage = (
    attacker: Actor,
    target: Actor,
    action: KnownAction,
    sure = false,
  ): number => {
    const { resolution } = action.activation;
    switch (resolution.kind) {
      case "attack": {
        const hit = sure ? 1 : hitChance(attacker, target, action, resolution);
        // A critical hit doubles the dice, about one hit in twenty.
        const dealt =
          averageDamage(attacker, target, resolution.damage) +
          riders(attacker, target, resolution) +
          extraDice(attacker, target, action);
        return hit * (dealt * 1.05 + hitSaveDamage(attacker, target, action));
      }
      case "save": {
        const saved = sure
          ? 0
          : saveChance(attacker, target, action, resolution);
        const dealt = averageDamage(attacker, target, resolution.damage);
        const half = resolution.onSuccessDamage === "half" ? dealt / 2 : 0;
        return (1 - saved) * dealt + saved * half;
      }
      case "automatic":
        return averageDamage(attacker, target, resolution.damage);
      default:
        return resolution satisfies never;
    }
  };

  const harms = (action: KnownAction): boolean => {
    const { targeting, trigger } = action.activation;
    return (
      !trigger &&
      "side" in targeting &&
      targeting.side === "enemy" &&
      "damage" in action.activation.resolution &&
      action.activation.resolution.damage.length > 0
    );
  };

  // A routine's attacks on one target in turn. After a hit that knocks it prone, the attacks that follow
  // count the chance it lies there, as an ogre's second blow does.
  const routineDamage = (
    attacker: Actor,
    target: Actor,
    steps: readonly KnownAction[],
    sure: boolean,
  ): number => {
    const floored =
      hasCondition(target, "prone") || immuneToCondition(stats(target), "prone")
        ? null
        : {
            ...target,
            activeEffects: [
              ...target.activeEffects,
              {
                sourceId: "worth:prone",
                ends: "spellDuration" as const,
                casterId: attacker.id,
                modifier: {
                  kind: "condition" as const,
                  condition: "prone" as const,
                },
              },
            ],
          };
    let down = 0; // the chance an earlier step left it prone
    let total = 0;
    for (const step of steps) {
      const upright = expectedDamage(attacker, target, step, sure);
      total +=
        floored && down > 0
          ? (1 - down) * upright +
            down * expectedDamage(attacker, floored, step, sure)
          : upright;
      const { resolution } = step.activation;
      if (
        floored &&
        resolution.kind === "attack" &&
        resolution.onHit.some(
          (effect) =>
            effect.kind === "applyCondition" && effect.condition === "prone",
        )
      ) {
        const hit = sure ? 1 : hitChance(attacker, target, step, resolution);
        down += (1 - down) * hit;
      }
    }
    return total;
  };

  // Eye Rays: what the rays it rolls deal, on average, for each roll it makes.
  const rolledDamage = (
    step: KnownAction,
    own: Stats,
    against: (steps: readonly KnownAction[]) => number,
  ): number | null => {
    const { resolution } = step.activation;
    const rolled =
      resolution.kind === "automatic"
        ? resolution.effects.find((item) => item.kind === "randomAction")
        : undefined;
    if (rolled?.kind !== "randomAction") return null;
    const picks = own.actions.filter(
      (item) => rolled.of.includes(item.name) && harms(item),
    );
    return picks.length > 0
      ? (picks.reduce((total, pick) => total + against([pick]), 0) *
          rolled.times) /
          rolled.of.length
      : 0;
  };

  // Legendary actions come back every round, so a legend's round adds the most its uses can deal.
  // shortcut: a made action's recharge and lair actions aren't counted; count them if bosses still play harder than judged.
  const legendaryRound = (
    actor: Actor,
    own: Stats,
    foeCount: number,
    against: (steps: readonly KnownAction[]) => number,
  ): number => {
    const legendary = legendOf(actor, context).legendary;
    if (!legendary) return 0;
    const choices = legendary.actions
      .map((item, index) => {
        const steps: readonly KnownAction[] = item.activation
          ? [
              {
                id: `legendary:${String(index)}`,
                name: item.name,
                activation: item.activation,
                spellLevel: null,
              },
            ]
          : (item.makes ?? []).flatMap((name) => {
              const found = own.actions.find((action) => action.name === name);
              return found ? [found] : [];
            });
        const rolled = steps.reduce(
          (total, step) => total + (rolledDamage(step, own, against) ?? 0),
          0,
        );
        const harmful = steps.filter(harms);
        const area = harmful.some(
          (step) => "area" in step.activation.targeting,
        );
        return {
          ...item,
          damage:
            rolled +
            (harmful.length
              ? against(harmful) * (area ? Math.min(2, foeCount) : 1)
              : 0),
        };
      })
      .filter((item) => item.damage > 0)
      .sort((a, b) => b.damage / b.cost - a.damage / a.cost);
    let left = state.combat?.lair
      ? (legendary.usesInLair ?? legendary.uses)
      : legendary.uses;
    let total = 0;
    for (const item of choices) {
      const times = item.oncePerRound
        ? Math.min(1, Math.floor(left / item.cost))
        : Math.floor(left / item.cost);
      total += times * item.damage;
      left -= times * item.cost;
    }
    return total;
  };

  const roundDamage = (actor: Actor, free: boolean, sure = false): number => {
    const own = stats(actor);
    const foes = standing(knownFoes(state, actor, context)).slice(0, 6);
    if (foes.length === 0) return 0;
    const against = (steps: readonly KnownAction[]): number =>
      foes.reduce(
        (total, foe) => total + routineDamage(actor, foe, steps, sure),
        0,
      ) / foes.length;
    const byId = new Map(own.actions.map((item) => [item.id, item]));
    let best = 0;
    for (const action of own.actions) {
      const { cost, targeting, projectiles } = action.activation;
      const rolled = cost.includes("action")
        ? rolledDamage(action, own, against)
        : null;
      if (rolled !== null) {
        best = Math.max(best, rolled);
        continue;
      }
      if (!harms(action) || !cost.includes("action")) continue;
      if (free && cost.some((item) => item !== "action")) continue;
      // Resources and slots it still has, whatever is left of this turn.
      const affordable = canAfford(
        action,
        {
          ...actor,
          budget: { action: true, bonusAction: true, reaction: true },
        },
        own,
      );
      if (!affordable) continue;
      const routine = attackRoutine(action, actor, own);
      const each = against(routine.map((id) => byId.get(id) ?? action));
      const spread =
        "area" in targeting
          ? Math.min(2, foes.length)
          : (projectiles ??
            Math.min(
              "creatures" in targeting ? targeting.creatures : 1,
              foes.length,
            ));
      best = Math.max(best, each * spread);
    }
    best += legendaryRound(actor, own, foes.length, against);
    // The difficulty setting scales only the damage the party takes (core/combat/effects.ts).
    return actor.side === "party" ? best : best * partyShare;
  };
  const threat = cached((actor) => roundDamage(actor, false));
  const freeThreat = cached((actor) => roundDamage(actor, true));
  const hardestRound = cached((actor) => roundDamage(actor, false, true));

  // Holds, the foes' turns a creature takes each round, on average, weighed as CONDITION_WORTH weighs them, which
  // threat's damage alone misses: Eye Rays that hold a foe, as Paralyzing or Sleep, and a bonus action that does,
  // as a Speaker Devil's Utterance of Pain stunning everyone around it, on top of its attacks.
  // shortcut: no hold an action casts in place of attacking counts, since the pressure cap was measured without them.
  const rolledHolds = (actor: Actor): number => {
    const own = stats(actor);
    const targets = standing(knownFoes(state, actor, context)).slice(0, 6);
    if (targets.length === 0) return 0;
    const turnsHeld = (ray: KnownAction): number => {
      const { resolution } = ray.activation;
      if (resolution.kind !== "save") return 0;
      return (
        targets.reduce((total, target) => {
          const saved = saveChance(actor, target, ray, resolution);
          const held = resolution.onFail.reduce((most, effect) => {
            if (
              effect.kind !== "applyCondition" ||
              immuneToCondition(stats(target), effect.condition)
            ) {
              return most;
            }
            // A fight has about three rounds left to hold it for.
            const span = effect.endsOnDamage
              ? 1
              : typeof effect.duration === "object" &&
                  "until" in effect.duration
                ? 1
                : effect.repeatSave
                  ? Math.min(3, 1 / Math.max(0.25, saved))
                  : 3;
            return Math.max(
              most,
              (CONDITION_WORTH[effect.condition] ?? 0) * span,
            );
          }, 0);
          return total + (1 - saved) * held;
        }, 0) / targets.length
      );
    };
    const rolls = (activation: KnownAction["activation"]): number => {
      const { resolution } = activation;
      const rolled =
        resolution.kind === "automatic"
          ? resolution.effects.find((item) => item.kind === "randomAction")
          : undefined;
      if (rolled?.kind !== "randomAction") return 0;
      const picks = own.actions.filter((item) => rolled.of.includes(item.name));
      return (
        (picks.reduce((total, pick) => total + turnsHeld(pick), 0) *
          rolled.times) /
        rolled.of.length
      );
    };
    const main = Math.max(
      0,
      ...own.actions
        .filter((item) => item.activation.cost.includes("action"))
        .map((item) => rolls(item.activation)),
    );
    const legendary = legendOf(actor, context).legendary;
    const uses = legendary
      ? state.combat?.lair
        ? (legendary.usesInLair ?? legendary.uses)
        : legendary.uses
      : 0;
    const glares = Math.max(
      0,
      ...(legendary?.actions ?? []).map((item) =>
        item.activation
          ? rolls(item.activation) * Math.floor(uses / item.cost)
          : 0,
      ),
    );
    // A bonus action's hold reaches as many foes as threat's spread counts; one it can't take every turn, as a
    // recharge or a use a day, a third as often.
    const bonus = Math.max(
      0,
      ...own.actions.map((item) => {
        const { cost, targeting } = item.activation;
        if (!cost.includes("bonusAction") || cost.includes("action")) return 0;
        const budget = { action: true, bonusAction: true, reaction: true };
        if (!canAfford(item, { ...actor, budget }, own)) return 0;
        const reach =
          "area" in targeting
            ? Math.min(2, targets.length)
            : Math.min(
                "creatures" in targeting ? targeting.creatures : 1,
                targets.length,
              );
        const often = cost.every((part) => part === "bonusAction") ? 1 : 1 / 3;
        return turnsHeld(item) * reach * often;
      }),
    );
    return main + glares + bonus;
  };

  const party = standing(allies(state, side));
  const foes = standing(knownFoes(state, side, context));
  const sum = (list: readonly Actor[], of: (actor: Actor) => number): number =>
    list.reduce((total, item) => total + of(item), 0);
  // The party's turns the foes' rays take, as a share of its turns, deal that much less.
  const held = Math.min(
    0.75,
    sum(foes, rolledHolds) / Math.max(1, party.length),
  );
  const partyDamage = Math.max(1, sum(party, threat) * (1 - held));
  const foesDamage = Math.max(1, sum(foes, threat));
  const toWin = sum(foes, (item) => item.hp) / partyDamage;
  const toLose = sum(party, (item) => item.hp) / foesDamage;
  const horizon = clamp(toWin, 1, 4);
  // Losing (toWin above toLose): spend everything. Winning in a round or two: save slots for later fights.
  const pressure = toWin / Math.max(0.5, toLose);
  const slotPrice = clamp(0.6 - 0.6 * pressure, 0.03, 0.5);
  const meanFoeThreat = foes.length > 0 ? foesDamage / foes.length : 1;
  // The most one foe could deal in a round if everything hit.
  const worstFoe = Math.max(1, ...foes.map(hardestRound));
  // What a point of damage on an average foe is worth.
  const rate =
    meanFoeThreat /
    Math.max(1, sum(foes, (item) => item.hp) / Math.max(1, foes.length));
  // An effect lasting `span` rounds does that share of the fight.
  const lasting = (span: number): number => Math.min(span, horizon) / horizon;

  // A foe's share of HP taken, times what it deals a round. A harmless foe still has to go.
  const hurtWorth = (target: Actor, dealt: number, foe: boolean): number => {
    if (isDown(target) || dealt <= 0) return 0;
    const share = Math.min(1, dealt / Math.max(1, target.hp + target.tempHp));
    if (foe) return share * Math.max(threat(target), 0.25 * meanFoeThreat);
    // Catching a friend costs more than the same blow on a foe gains.
    return (
      -1.5 *
      share *
      (Math.max(threat(target), meanFoeThreat) +
        (target.id === side.id ? meanFoeThreat : 0))
    );
  };

  // The run ends if the player's character dies, so keeping it up counts for more.
  const playerWeight = (target: Actor): number =>
    target.id === PLAYER_ACTOR ? 2 : 1;

  // Bringing a downed ally back gives its turns back, and stops its death saves. Topping up a standing one
  // counts only while the hardest hitter could drop it before it acts again.
  // A raising, aimed at the dead, is worth what getting a downed one up is. Nothing else heals the dead.
  const healWorth = (
    target: Actor,
    amount: number,
    raising = false,
  ): number => {
    if (amount <= 0 || (isDead(target) && !raising)) return 0;
    const maxHp = stats(target).maxHp;
    const value = Math.max(threat(target), 0.5 * meanFoeThreat);
    if (isDown(target)) return value * playerWeight(target);
    return keepUpWorth(target, Math.min(amount, maxHp - target.hp));
  };

  // HP kept on a standing creature, by healing it or by sparing it hits.
  function keepUpWorth(target: Actor, kept: number): number {
    if (kept <= 0 || isDown(target)) return 0;
    const value = Math.max(threat(target), 0.5 * meanFoeThreat);
    const risk = clamp(1.25 - target.hp / worstFoe, 0, 1);
    return (
      (risk * value * playerWeight(target) + 0.05 * value) *
      (kept / stats(target).maxHp)
    );
  }

  // Whether a foe could attack the creature on its next turn: awake, and with a harmful action that reaches it
  // now or from a square it can walk to.
  const canReach = (foe: Actor, target: Actor): boolean => {
    if (hasCondition(foe, ...INCAPACITATING)) return false;
    if (!foe.position || !target.position) return true;
    const own = stats(foe);
    const harmful = own.actions.filter(harms);
    const reachesFrom = (square: Square): boolean =>
      harmful.some((action) => {
        const moved = { ...foe, position: square };
        return inReach(action, moved, state, context).some(
          (item) => item.id === target.id,
        );
      });
    return (
      reachesFrom(foe.position) ||
      moveSquares(foe, state, own, context).some(({ square }) =>
        reachesFrom(square),
      )
    );
  };

  // Dodge spares about two hits in five, worth something to whoever the foes go for: the one lowest on HP.
  const dodgeWorth = (actor: Actor): number => {
    const lowest = Math.min(...party.map((item) => item.hp));
    if (!actor.budget.action || actor.hp > lowest) return 0;
    const coming = foes.filter((foe) => canReach(foe, actor));
    return keepUpWorth(actor, 0.4 * sum(coming, threat));
  };

  const rounds = (
    duration: Extract<LeafEffect, { duration: unknown }>["duration"],
    saved: number,
    repeatSave: boolean,
    endsOnDamage: boolean,
  ): number => {
    if (endsOnDamage) return 1;
    const lasting =
      duration === "instantaneous"
        ? 0.5
        : typeof duration === "object" && "until" in duration
          ? 1
          : horizon;
    return repeatSave ? Math.min(lasting, 1 / Math.max(0.25, saved)) : lasting;
  };

  const modifierWorth = (
    modifier: Modifier,
    target: Actor,
    foe: boolean,
    span: number,
  ): number => {
    // Confusion takes the turn about two times in three, and Compelled Duel hampers attacks on all but one.
    if (modifier.kind === "confused") {
      return (
        0.6 *
        modifierWorth(
          { kind: "actionLimit", noActions: true },
          target,
          foe,
          span,
        )
      );
    }
    if (modifier.kind === "duel") {
      return modifierWorth(
        { kind: "disadvantage", on: "attacks" },
        target,
        foe,
        span,
      );
    }
    const own = threat(target);
    if (foe) {
      switch (modifier.kind) {
        case "lingeringDamage":
          return hurtWorth(
            target,
            averageDamage(side, target, modifier.damage) *
              Math.min(span, horizon) *
              0.75,
            true,
          );
        case "hitDamage":
          // Hunter's Mark or Hex: each of the caster's hits a round adds it.
          return hurtWorth(
            target,
            averageDamage(side, target, [modifier.damage]) *
              Math.max(1, stats(side).multiattack) *
              0.6 *
              Math.min(span, horizon),
            true,
          );
        case "disadvantage":
          return modifier.on === "attacks"
            ? 0.35 * own * lasting(span)
            : 0.1 * own * lasting(span);
        case "advantage":
          return modifier.on === "attacksAgainst"
            ? 0.15 * Math.max(own, meanFoeThreat) * lasting(span)
            : 0;
        case "vulnerability":
          return 0.2 * Math.max(own, meanFoeThreat) * lasting(span);
        // A die off its rolls, as Bane's, is about what Bless's die gives an ally.
        case "bonus":
          return modifier.subtract && modifier.to !== "checks"
            ? 0.12 * own * lasting(span)
            : 0;
        case "damageBonus":
          return modifier.subtract ? 0.15 * own * lasting(span) : 0;
        // Shut away, it does nothing for as long as it lasts; one that can break out lasts about three rounds.
        case "sealed":
          return (
            0.9 *
            Math.max(own, 0.25 * meanFoeThreat) *
            lasting(modifier.escape ? Math.min(span, 3) : span)
          );
        // Slow's limits: no actions is most of a turn, one of action or Bonus Action and one attack about a third.
        case "actionLimit":
          return (
            (modifier.noActions
              ? 0.9
              : (modifier.oneAction || modifier.oneAttack ? 0.3 : 0) +
                (modifier.noReactions ? 0.05 : 0) +
                (modifier.speed === "half" || modifier.speed === "none"
                  ? 0.05
                  : 0)) *
            own *
            lasting(span)
          );
        // Under the caster's control it stops fighting for its side and fights for the caster's.
        case "controlled":
          return 1.6 * own * lasting(span);
        // Driven about on its turns: one that then does nothing more has lost most of the turn.
        case "compelled":
          return (modifier.endsTurn ? 0.8 : 0.3) * own * lasting(span);
        // Its attacks go at whoever is nearest, often its own friends.
        case "furious":
          return 0.6 * own * lasting(span);
        default:
          return 0;
      }
    }
    switch (modifier.kind) {
      case "bonus":
        if (modifier.subtract) {
          return modifier.to === "attacksAgainst"
            ? 0.1 * meanFoeThreat * lasting(span) // Blade Ward
            : 0;
        }
        return ["attacks", "ac", "saves"].includes(modifier.to)
          ? 0.12 * Math.max(own, meanFoeThreat * 0.5) * lasting(span)
          : modifier.to === "maxHp"
            ? 0.05 * meanFoeThreat * lasting(span)
            : // Stealth matters to one that can Hide as a Bonus Action.
              modifier.skill === "stealth" &&
                stats(target).passives.some(
                  (passive) =>
                    passive.kind === "bonusTactics" &&
                    passive.tactics.includes("hide"),
                )
              ? 0.05 * own * lasting(span)
              : 0;
      // Attacks against it with Advantage are a cost, as Reckless Attack's, about what Disadvantage on them is worth.
      case "advantage":
        return modifier.on === "attacksAgainst"
          ? -0.2 * meanFoeThreat * lasting(span)
          : (modifier.on === "attacks" ? 0.25 : 0.05) * own * lasting(span);
      case "disadvantage": {
        if (modifier.on !== "attacksAgainst") return 0;
        // Only against the foes it names, as Protection from Evil and Good's.
        const { attackers } = modifier;
        const named = attackers
          ? foes.filter((foe) =>
              attackers.includes(stats(foe).creatureType ?? ""),
            ).length / Math.max(1, foes.length)
          : 1;
        return 0.2 * named * meanFoeThreat * lasting(span);
      }
      case "hitDamage":
      case "damageBonus":
        return 0.2 * own * lasting(span);
      case "resistance":
        return 0.08 * meanFoeThreat * lasting(span);
      case "acFormula":
        return 0.05 * meanFoeThreat * lasting(span);
      case "seeInvisible":
      case "sense":
        return (modifier.kind === "seeInvisible" ||
          modifier.sense !== "darkvision") &&
          foes.some((foe) => unseenInvisible(foe, target, context))
          ? 0.25 * Math.max(own, meanFoeThreat * 0.5) * lasting(span)
          : 0;
      // A new Speed helps one that's faster with it, or that crosses the map's rough ground with it.
      case "movementMode": {
        const speeds = speedsOf(target, stats(target));
        if (speeds.has(modifier.mode)) return 0;
        const faster =
          (modifier.feet ?? stats(target).speed) > Math.max(...speeds.values());
        const rough =
          difficultSquares(state).size > 0 &&
          ![...speeds.keys()].some(crossesDifficult);
        return faster || rough ? 0.08 * own * lasting(span) : 0;
      }
      // Freedom of Movement helps one held in a grapple, or one slowed by the map's rough ground.
      case "unhindered": {
        const speeds = speedsOf(target, stats(target));
        const rough =
          difficultSquares(state).size > 0 &&
          ![...speeds.keys()].some(crossesDifficult);
        return rough || hasCondition(target, "grappled")
          ? 0.08 * own * lasting(span)
          : 0;
      }
      // Tremorsense finds foes the party can't see, in fog.
      case "tremorsense":
        return target.side === "party" &&
          foes.length < standing(enemies(state, side)).length &&
          tremorsenseOf(target, stats(target)) < modifier.feet
          ? 0.1 * Math.max(own, meanFoeThreat * 0.5) * lasting(span)
          : 0;
      // Haste's extra attack each turn, and its AC.
      case "hasted":
        return 0.45 * own * lasting(span);
      // A Potion of Giant Strength's score: about a tenth of its threat for each point its attack modifier rises.
      case "setScore": {
        const scores = stats(target).abilities;
        const gain =
          Math.floor((modifier.score - 10) / 2) -
          Math.floor((scores[modifier.ability] - 10) / 2);
        return gain > 0 &&
          (modifier.ability === "str" || modifier.ability === "dex")
          ? 0.1 * gain * own * lasting(span)
          : 0;
      }
      // Sealing or slowing a friend costs it what it would cost a foe.
      case "sealed":
        return -0.9 * own * lasting(span);
      case "actionLimit":
        return -0.3 * own * lasting(span);
      // A duplicate or a ward turns away about a hit in three while it lasts; Death Ward one drop.
      case "images":
        return 0.3 * meanFoeThreat * lasting(span);
      case "sanctuary":
        return 0.3 * meanFoeThreat * lasting(span);
      case "deathWard":
        return 0.2 * meanFoeThreat;
      case "retaliate":
        return 0.05 * meanFoeThreat * lasting(span);
      default:
        return 0;
    }
  };

  const effectWorth = (
    effect: LeafEffect,
    actor: Actor,
    target: Actor,
    action: KnownAction,
    saved: number,
  ): number => {
    const foe = target.side !== actor.side;
    // A heal does nothing on one that can't regain Hit Points, as under a death tyrant's Negative Energy Cone.
    const unhealable =
      cannotHeal(target) || healingStopped(target, state, context);
    switch (effect.kind) {
      // Teleport's getaway is worth taking only where the bot would run anyway: foes far outlasting the party.
      case "escape": {
        if (!state.combat?.canFlee) return 0;
        const left = (list: readonly Actor[]) =>
          list
            .filter((item) => !isDown(item))
            .reduce((sum, item) => sum + item.hp, 0);
        const foes = Object.values(state.actors).filter(
          (item) => item.side !== actor.side,
        );
        const friends = Object.values(state.actors).filter(
          (item) => item.side === actor.side,
        );
        return left(foes) > 3 * left(friends) ? 100 : 0;
      }
      // A table's rows, each by its share of the die, aimed as the row says; a channeled spirit's only its face.
      case "rollTable": {
        const table = tableOf(effect.from, context);
        if (!table) return 0;
        const kept = effect.channeled
          ? actor.activeEffects.find(
              ({ modifier }) =>
                modifier.kind === "channeled" && modifier.from === effect.from,
            )?.modifier
          : undefined;
        if (effect.channeled && kept?.kind !== "channeled") return 0;
        const face = kept?.kind === "channeled" ? kept.face : undefined;
        return table.rows.reduce((total, row) => {
          if (face !== undefined && (face < row.min || face > row.max)) {
            return total;
          }
          const share =
            face !== undefined ? 1 : (row.max - row.min + 1) / table.die;
          const spell = row.spell
            ? SpellSchema.safeParse(context.content(row.spell)).data
            : undefined;
          const resolution = spell?.activation?.resolution ?? row.resolution;
          if (!resolution) return total;
          const step: KnownAction = {
            ...action,
            activation: { ...action.activation, resolution },
          };
          const aimed = [
            ...(row.targets.includes("self") ? [actor] : []),
            ...(row.targets.includes("target") ? [target] : []),
          ];
          return (
            total +
            share *
              aimed.reduce((sum, item) => sum + worthOn(actor, item, step), 0)
          );
        }, 0);
      }
      case "heal": {
        if (foe || unhealable) return 0;
        const room = stats(target).maxHp - Math.max(target.hp, 0);
        const each = rollAmount(effect.amount, stats(actor), AVERAGE);
        // A pool heals what it can of the room, a full heal all of it.
        const pool = effect.pool
          ? poolHealing(
              effect.pool,
              effect.amount,
              room,
              actor,
              stats(actor),
              AVERAGE,
            ).healed
          : null;
        const { targeting } = action.activation;
        return healWorth(
          target,
          effect.full ? room : (pool ?? each),
          "dead" in targeting && targeting.dead === true,
        );
      }
      case "hitDieHeal": {
        const die = nextHitDie(target, context);
        return foe || !die || unhealable
          ? 0
          : healWorth(
              target,
              rollAmount(
                { dice: `1${die}`, bonus: effect.bonus },
                stats(actor),
                AVERAGE,
              ),
            );
      }
      case "tempHp":
        return foe ||
          isDown(target) ||
          (effect.reaction && !target.budget.reaction)
          ? 0
          : // They don't stack, so only what they'd add over the ones held now counts.
            0.5 *
              healWorth(
                target,
                rollAmount(effect.amount, stats(actor), AVERAGE) /
                  // Power Word Fortify's 120 are shared among as many as it can reach.
                  (effect.divided && "creatures" in action.activation.targeting
                    ? action.activation.targeting.creatures
                    : 1) -
                  target.tempHp,
              );
      case "applyCondition": {
        const { condition } = effect;
        const weight = CONDITION_WORTH[condition] ?? 0;
        if (
          hasCondition(target, condition) ||
          immuneToCondition(stats(target), condition) ||
          isDown(target) ||
          (effect.hpAtMost !== undefined && target.hp > effect.hpAtMost) ||
          (effect.maxSize !== undefined &&
            sizeOf(target, context) > SIZES.indexOf(effect.maxSize))
        ) {
          return 0;
        }
        const span = rounds(
          effect.duration,
          saved,
          effect.repeatSave || effect.endSave !== undefined,
          effect.endsOnDamage,
        );
        if (foe) {
          return (
            weight *
            Math.max(threat(target), 0.25 * meanFoeThreat) *
            lasting(span)
          );
        }
        return condition === "invisible"
          ? 0.3 * threat(target) * lasting(span)
          : 0;
      }
      case "stabilize":
        return !foe && isDown(target) && !isStable(target)
          ? 0.3 * meanFoeThreat
          : 0;
      case "removeCondition":
        return !foe && hasCondition(target, effect.condition)
          ? 0.5 * Math.max(threat(target), meanFoeThreat * 0.5)
          : 0;
      case "cure": {
        const condition = foe ? null : cureFor(target, effect.conditions);
        return condition
          ? (CONDITION_WORTH[condition] ?? 0.1) *
              Math.max(threat(target), meanFoeThreat * 0.5)
          : 0;
      }
      // Losing a friend to a monster's side for good is never worth it, as swallowing an Orb of Damara.
      case "becomeMonster":
        return foe ? 0 : -1000 * Math.max(1, meanFoeThreat);
      // A foe in a weak Beast's shape has lost most of what it does, like an Incapacitated one, until its
      // borrowed Hit Points run out.
      // A friend in a stronger shape deals more each round it lasts, with the form's Hit Points to spend first.
      case "polymorph": {
        if (isDown(target) || formOf(target) !== null) return 0;
        const forms = formsFor(effect, target, context);
        if (foe) {
          return forms.length > 0
            ? 0.8 *
                Math.max(threat(target), 0.25 * meanFoeThreat) *
                lasting(rounds(effect.duration, saved, false, false))
            : 0;
        }
        const best = forms.at(-1);
        if (!best) return 0;
        const formed: Actor = {
          ...target,
          activeEffects: [
            ...target.activeEffects,
            {
              sourceId: action.id,
              casterId: actor.id,
              modifier: {
                kind: "form",
                monster: best.id,
                ...(effect.keep ? { keep: effect.keep } : {}),
              },
              ends: "spellDuration",
            },
          ],
        };
        return (
          rate *
            Math.max(0, threat(formed) - threat(target)) *
            Math.min(horizon, rounds(effect.duration, 0, false, false)) +
          (effect.tempHp ? 0.5 * healWorth(target, best.hp) : 0)
        );
      }
      // Ending a foe's help or an ally's harm is worth about what the effect was doing, a round or two of it.
      case "dispel":
        return dispellable(
          target,
          effect.maxLevel,
          context.state,
          context,
          effect.hostile,
        ).reduce((sum, { casterId }) => {
          const helps = context.state.actors[casterId]?.side === target.side;
          return helps === foe
            ? sum + 0.3 * Math.max(threat(target), meanFoeThreat * 0.5)
            : sum;
        }, 0);
      case "modifier": {
        // The same effect from the same source is already doing its work.
        if (
          target.activeEffects.some(
            (item) => item.sourceId === action.id && item.casterId === actor.id,
          )
        ) {
          return 0;
        }
        // A boost to its own next attack is wasted once it has no Action left to attack with.
        const { modifier } = effect;
        const ownAttack =
          (modifier.kind === "advantage" && modifier.on === "attacks") ||
          (modifier.kind === "bonus" && modifier.to === "attacks");
        if (
          target.id === actor.id &&
          ownAttack &&
          !actor.budget.action &&
          typeof effect.duration === "object" &&
          "until" in effect.duration
        ) {
          return 0;
        }
        const span = rounds(effect.duration, saved, false, false);
        return modifierWorth(effect.modifier, target, foe, span);
      }
      // True Strike or Swift Quiver: as much as the weapon's own attacks.
      // shortcut: how the spell changes the attack isn't counted.
      case "weaponAttack": {
        const weapon = stats(actor).actions.find(
          (item) =>
            weaponFits(item, effect.change, context) &&
            reaches(item, actor, target),
        );
        return weapon && foe
          ? effect.times * worthOn(actor, target, weapon)
          : 0;
      }
      case "extraAction":
        return actor.budget.action ? 0 : rate * threat(actor);
      // Time Stop: its turns in a row are worth about one more turn, since attacking ends them.
      case "extraTurns":
        return target.id === actor.id ? 1.5 * rate * threat(actor) : 0;
      // What the creatures deal in the rounds they last, as an extra Action's damage is worth.
      // shortcut: the hits they draw away from the party count for nothing.
      case "summon":
        return target.id === actor.id
          ? summonedActors(effect, action, actor, stats(actor), context).reduce(
              (sum, summoned) =>
                sum +
                rate *
                  threat(summoned) *
                  Math.min(horizon, rounds(effect.duration, 0, false, false)),
              0,
            )
          : 0;
      // What the familiar's commanded action does from where it stands, as Energy Pulse's burst.
      case "commandFamiliar": {
        const familiar =
          target.id === actor.id
            ? commandedFamiliar(effect, actor, state)
            : null;
        const commanded =
          familiar &&
          stats(familiar).actions.find((item) => item.name === effect.action);
        return familiar && commanded
          ? resolveTargets(ALL, commanded, familiar, context).reduce(
              (sum, item) => sum + worthOn(familiar, item, commanded),
              0,
            )
          : 0;
      }
      // A Steel Defender's or Primal Companion's best action, which it takes only once commanded.
      case "commandCompanion": {
        if (target.id !== actor.id) return 0;
        return Math.max(
          0,
          ...Object.values(state.actors).flatMap((companion) =>
            companion.source.kind === "summon" &&
            companion.source.lasting &&
            companion.source.casterId === actor.id &&
            !isDown(companion) &&
            !companion.activeEffects.some(
              ({ modifier }) => modifier.kind === "commanded",
            )
              ? stats(companion).actions.map((item) =>
                  resolveTargets(ALL, item, companion, context).reduce(
                    (sum, aimed) => sum + worthOn(companion, aimed, item),
                    0,
                  ),
                )
              : [],
          ),
        );
      }
      // Thorns: about two squares of them walked by each creature caught. Darkness or fog: worth something only
      // to a caster who sees through it, against the foes it hides.
      case "zone":
        if (effect.zone === "wall") return wallWorth(actor, target, foe);
        if (effect.zone === "sunlight") return sunlightWorth(target, foe);
        if (
          effect.part === undefined
            ? action.activation.area
            : action.activation.areas?.[effect.part]
        ) {
          return areaWorth(
            action,
            actor,
            target,
            effect.follows === true,
            effect.part,
          );
        }
        if (effect.zone === "thorns") {
          return hurtWorth(
            target,
            2 * averageDamage(actor, target, effect.damage ?? []),
            foe,
          );
        }
        return foe &&
          effect.zone !== "light" &&
          effect.zone !== "dim" &&
          seesThrough(actor, effect.zone, context) > 0
          ? 0.25 * Math.max(threat(target), 0.25 * meanFoeThreat)
          : 0;
      default:
        return 0;
    }
  };

  // An area that acts each turn: what it does once, for the rounds a creature is likely to stay in it, longer for
  // one that moves with its caster. What it gives those in it counts as a modifier would.
  const areaWorth = (
    action: KnownAction,
    actor: Actor,
    target: Actor,
    follows: boolean,
    part?: number,
  ): number => {
    const area =
      part === undefined
        ? action.activation.area
        : action.activation.areas?.[part];
    if (!area) return 0;
    const foe = target.side !== actor.side;
    if ((area.side === "enemy" && !foe) || (area.side === "ally" && foe)) {
      return 0;
    }
    const stay = Math.min(horizon, follows ? 3 : 2);
    const each = area.resolution
      ? worthOn(actor, target, {
          ...action,
          activation: { ...action.activation, resolution: area.resolution },
        })
      : 0;
    // Silence or an Antimagic Field keeps a foe that casts from casting there.
    const casts =
      area.noSpells !== undefined &&
      foe &&
      stats(target).actions.some(
        (item) => spellLevelOf(item.id, target, context) !== null,
      );
    return (
      each * stay +
      [...(area.grants ?? []), ...(area.places ?? [])].reduce(
        (sum, modifier) => sum + modifierWorth(modifier, target, foe, stay),
        0,
      ) +
      ((area.difficult || area.terrain || area.cost) && foe
        ? (area.cost ? 0.1 : 0.05) * threat(target)
        : 0) +
      (casts ? 0.3 * threat(target) * lasting(stay) : 0)
    );
  };

  // Sunlight on a foe it hampers: Disadvantage on its rolls, and the damage it takes there each turn.
  const sunlightWorth = (target: Actor, foe: boolean): number => {
    if (!foe) return 0;
    const stay = Math.min(horizon, 2);
    return stats(target).passives.reduce((sum, passive) => {
      if (passive.kind !== "lightSensitive" || passive.light !== "sunlight") {
        return sum;
      }
      const hampered = passive.disadvantage.includes("attacks") ? 0.35 : 0.1;
      return (
        sum +
        hampered * threat(target) * lasting(stay) +
        hurtWorth(
          target,
          stay * averageDamage(target, target, passive.damage),
          true,
        )
      );
    }, 0);
  };

  // A wall round the area keeps the foes inside from the party for a while, and a friend inside with them.
  const wallWorth = (actor: Actor, target: Actor, foe: boolean): number =>
    (foe ? 0.5 : -0.5) *
    Math.max(threat(target), 0.25 * meanFoeThreat) *
    lasting(Math.min(horizon, 3)) *
    (actor.id === target.id ? 0 : 1);

  // What one use does to one creature, with `share` of the damage aimed at it (darts split up).
  const worthOn = (
    actor: Actor,
    target: Actor,
    action: KnownAction,
    share = 1,
  ): number => {
    const { resolution } = action.activation;
    const foe = target.side !== actor.side;
    if (foe && pacified(target)) return 0; // left be, as harming it would bring it back into the fight
    const dealt = expectedDamage(actor, target, action) * share;
    let total = hurtWorth(target, dealt, foe);
    const leaves = (
      list: readonly LeafEffect[],
      chance: number,
      saved: number,
    ): void => {
      for (const effect of list) {
        total += chance * effectWorth(effect, actor, target, action, saved);
      }
    };
    switch (resolution.kind) {
      case "attack": {
        const hit = hitChance(actor, target, action, resolution);
        leaves(resolution.onHit, hit, 1 - hit);
        leaves(resolution.onMiss, 1 - hit, 1 - hit);
        // A condition from the hit's save lasts as a failed save would leave it.
        const saved = hitSave(actor, target, action);
        if (resolution.onHitSave && saved !== null) {
          leaves(resolution.onHitSave.onFail, hit * (1 - saved), saved);
          leaves(resolution.onHitSave.onSuccess, hit * saved, saved);
        }
        break;
      }
      case "save": {
        const saved = saveChance(actor, target, action, resolution);
        leaves(resolution.onFail, 1 - saved, saved);
        leaves(resolution.onSuccess, saved, saved);
        break;
      }
      case "automatic":
        leaves(resolution.effects, 1, 0);
        break;
      default:
        resolution satisfies never;
    }
    return total;
  };

  // Several targets or darts, spent the way pickPolicy spends them: the best first, until each would drop.
  const spread = (
    actor: Actor,
    action: KnownAction,
    candidates: readonly Actor[],
    count: number,
    repeats: boolean,
  ): number => {
    const ranked = candidates
      .map((item) => ({ item, worth: worthOn(actor, item, action) }))
      .sort((a, b) => b.worth - a.worth);
    if (!repeats) {
      return ranked
        .slice(0, count)
        .reduce((total, { worth }) => total + Math.max(0, worth), 0);
    }
    let left = count;
    let total = 0;
    for (const { item } of ranked) {
      if (left <= 0) break;
      const each = expectedDamage(actor, item, action);
      const needed = Math.max(
        1,
        Math.ceil((item.hp + item.tempHp) / Math.max(1, each)),
      );
      const aimed = Math.min(left, needed);
      total += worthOn(actor, item, action, aimed);
      left -= aimed;
    }
    return total;
  };

  const worth = (
    actor: Actor,
    actionId: string,
    targetId: string,
    slot: string | undefined,
  ): number => {
    const level = slotLevelFor(actor, actionId, slot, context);
    const action = findAction(actor, actionId, context, level);
    const { targeting, projectiles } = action.activation;
    let gained: number;
    if (targetId === AIM_AREA) {
      const caught = aimsFor(action, actor, context)[0]?.caught ?? [];
      gained = caught.reduce(
        (total, item) => total + worthOn(actor, item, action),
        0,
      );
    } else if (targetId === ALL && "area" in targeting) {
      const side =
        targeting.side === "enemy"
          ? knownFoes(state, actor, context)
          : allies(state, actor);
      gained = side.reduce(
        (total, item) =>
          total + (isDead(item) ? 0 : worthOn(actor, item, action)),
        0,
      );
    } else if (targetId === PICK || targetId === ALL) {
      gained = spread(
        actor,
        action,
        inReach(action, actor, state, context),
        targetCount(findAction(actor, actionId, context), level),
        projectiles !== undefined,
      );
    } else {
      const target = state.actors[targetId];
      if (!target) return 0;
      const darts = projectiles ?? 1;
      gained = worthOn(actor, target, action, darts);
    }
    if (gained <= 0) return gained;
    // A spell cast over several turns pays off only once they've passed, if the fight lasts that long, and takes
    // each of their actions (combat/casting.ts).
    const rounds = castRoundsOf(action, actor, context);
    if (rounds !== undefined) gained /= rounds * rounds;
    // A bare Unarmed Strike gives up the mastery a mastered weapon would put on the hit, as Topple's.
    if (actionId === UNARMED_STRIKE && masters(actor)) {
      gained *= 0.75;
    }
    // What it spends: a slot by its level, a limited use or an item a little.
    const reference =
      rate * Math.max(1, freeThreat(actor), 0.5 * threat(actor));
    const { cost } = action.activation;
    const spent =
      (level !== undefined ? slotPrice * level * reference : 0) +
      cost.filter((item) => typeof item === "object").length *
        0.15 *
        reference +
      (actionId.startsWith(ITEM_PREFIX) ? 0.3 * reference : 0) +
      // A weapon thrown is out of hand until picked up, the last one the most.
      (actionId.startsWith(THROW_PREFIX)
        ? (throwsLeft(actor, actionId) > 1 ? 0.1 : 0.5) * reference
        : 0);
    return gained - spent;
  };

  return {
    context,
    stats,
    threat,
    freeThreat,
    horizon,
    slotPrice,
    pressure,
    worth,
    dodgeWorth,
    damageWorth: (target, dealt) =>
      hurtWorth(target, dealt, target.side !== side.side),
  };
}

// The most pressure (Judge.pressure) a fight may start with at each difficulty. One beyond it, such as a book
// fight written for a bigger party, has the party take less damage, just enough to bring it down to this;
// gentler fights keep the difficulty's own share.
// Measured with the smart bot on re-roll-books' adventures on 2026-12-08 (20 games each on two seed sets, with
// bonus-action holds counted): Normal at 0.7 puts those whose fights get softened at 18-43% defeats, Deadfall the
// highest. At 0.8 Deadfall lost 13 of 20 games, as did Rats' Run 12 before holds were counted.
export const MOST_PRESSURE = { story: 0.2, normal: 0.7, hard: 1 } as const;

// The share of damage the party takes in the fight that's starting, with every combatant in `context.state`, eased
// as far as the run has been (ease.ts).
export function damageToPartyFor(context: Context): number {
  const difficulty = context.state.difficulty ?? "normal";
  const base = DAMAGE_TO_PARTY[difficulty] * easeOf(context.state);
  const side = Object.values(context.state.actors).find(
    (actor) => actor.side === "party" && !isDown(actor),
  );
  if (!side) return base;
  // The run ends with the player's character, so a party leaning on a player near 0 HP is closer to losing
  // than its total HP says: count the player as holding only its own share of the foes' damage.
  const party = Object.values(context.state.actors).filter(
    (actor) =>
      actor.side === "party" && !isDown(actor) && familiarOwner(actor) === null,
  );
  const player = context.state.actors[PLAYER_ACTOR];
  const total = party.reduce((sum, actor) => sum + actor.hp, 0);
  const frail =
    player && !isDown(player)
      ? Math.max(1, total / (player.hp * party.length))
      : 1;
  const pressure = makeJudge(context, side).pressure * frail;
  const most = MOST_PRESSURE[difficulty];
  return pressure > most ? (base * most) / pressure : base;
}
