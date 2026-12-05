import {
  type ContentAccess,
  type Decision,
  PLAYER_ACTOR,
  type SceneAction,
  type SceneHere,
  type SystemEvent,
} from "#sdk";
import { z } from "zod";
import { meleeReachOf, moveSquares, provokers } from "../core/combat.ts";
import { HIT_DICE, itemUseOf, parseOption } from "../core/combat/ids.ts";
import { squareKey } from "../core/grid.ts";
import { OFFHAND, isTactic } from "../core/actions.ts";
import { carriedWeight, carryingCapacity } from "../core/carry.ts";
import {
  attunementLimit,
  boundTo,
  canAttune,
  canUse,
  foundText,
  sceneGearActions,
} from "../core/gear.ts";
import { coverBonus, coverFor } from "../core/sight.ts";
import { sceneSwapActions } from "../core/swap.ts";
import { partySight, revealedSquares, unseenFoe } from "../core/fog.ts";
import { coins } from "../core/shop.ts";
import { castId, sceneCastActions } from "../core/camp.ts";
import { SHAPE } from "../core/forms.ts";
import { shop } from "./shop.ts";
import { creation, featureInPlay } from "./creation.ts";
import { sheetCreation } from "./creation-sheet.ts";
import { legendOf, resistancesLeft } from "../core/legendary.ts";
import {
  type AreaView,
  type BoardExtra,
  type FightMap,
  wounds,
} from "./board-data.ts";
import { believes, squaresOf, zonesOf } from "../core/zones.ts";
import { dndCue } from "./cues.ts";
import { GLOSSARY_TERMS } from "../core/glossary.ts";
import { playing } from "../core/variant-rules.ts";
import {
  ABILITIES,
  ABILITY_NAMES,
  type Amount,
  type CharacterBuild,
  type Damage,
  EncounterSchema,
  ItemSchema,
  LootSchema,
  SKILL_ABILITIES,
  type Duration,
  type ScaleStep,
  type Skill,
  SpeciesSchema,
} from "../core/schemas.ts";
import {
  type Actor,
  type DndState,
  deathSaveOutcome,
  EVENT_SCHEMAS,
  equipped,
  isDead,
  isDown,
  isStable,
  mountOf,
  turnId,
} from "../core/state.ts";
import { parseState } from "./parse-state.ts";
import { printSheet } from "./print-sheet.ts";
import { officialSheet } from "./official-sheet.ts";
import {
  type KnownAction,
  type Stats,
  attackBonus,
  checkBonus,
  deriveStats,
  evaluateFormula,
  itemHealing,
  modifierFor,
  saveBonus,
  scaledDice,
  spellModifier,
  spellSaveDc,
} from "../core/stats.ts";
import {
  HIDE_SOURCE,
  TACTIC_WORDS,
  tacticSourceName,
} from "../core/tactics.ts";

const NamedSchema = z.object({ name: z.string() });
const TextSchema = z.object({ name: z.string(), text: z.string() });
const HitDieSchema = z.object({ hitDie: z.string() });

function contentText(access: ContentAccess, id: string) {
  const parsed = TextSchema.safeParse(access.content(id));
  return parsed.success ? parsed.data : null;
}

function amountText(amount: Amount, stats: Stats): string {
  const dice = scaledDice(amount, stats.scaling);
  const bonus = amount.bonus ? evaluateFormula(amount.bonus, stats) : 0;
  if (!dice) return String(bonus);
  return bonus === 0 ? dice : `${dice}${signed(bonus)}`;
}

function damageText(damage: readonly Damage[], stats: Stats): string {
  return damage
    .map((item) => `${amountText(item.amount, stats)} ${item.type}`)
    .join(" plus ");
}

// shortcut: flat numbers only, leaving out dice bonuses such as Bless and upcast dice.
function actionNumbers(action: KnownAction, stats: Stats): string {
  const { resolution } = action.activation;
  switch (resolution.kind) {
    case "attack": {
      const bonus = attackBonus(resolution, stats);
      return `${signed(bonus)} to hit, ${damageText(resolution.damage, stats)} damage on a hit.`;
    }
    case "save": {
      const dc =
        action.spellLevel === null
          ? evaluateFormula(resolution.dc, stats)
          : spellSaveDc(stats);
      const hurt =
        resolution.damage.length > 0
          ? `, ${damageText(resolution.damage, stats)} damage on a failure${resolution.onSuccessDamage === "half" ? ", half on a success" : ""}`
          : "";
      return `DC ${String(dc)} ${resolution.ability.toUpperCase()} save${hurt}.`;
    }
    case "automatic":
      return resolution.damage.length > 0
        ? `${damageText(resolution.damage, stats)} damage, no roll.`
        : "No roll needed.";
  }
}

function durationText(duration: Duration): string {
  if (typeof duration !== "object") return "instantaneous";
  if ("until" in duration) return "a turn";
  if ("text" in duration) return duration.text;
  const time =
    duration.minutes >= 60
      ? `${String(duration.minutes / 60)} hours`
      : `${String(duration.minutes)} minutes`;
  return "concentration" in duration ? `${time} with Concentration` : time;
}

// What a higher slot adds, for the action's details.
function upcastText(
  step: Exclude<ScaleStep, { slotOnly: true }>,
  level: number,
): string {
  if ("addRadius" in step) {
    return `Each slot level above ${String(level)} adds ${String(step.addRadius)} feet to its radius.`;
  }
  if ("addTargets" in step) {
    return `Each slot level above ${String(level)} adds ${String(step.addTargets)} target${step.addTargets > 1 ? "s" : ""}.`;
  }
  if ("durations" in step) {
    return `A higher slot makes it last longer: ${step.durations
      .map(
        ({ at, duration }) =>
          `${durationText(duration)} from level ${String(level + at)}`,
      )
      .join(", ")}.`;
  }
  const adds = [
    step.addDice
      ? `${step.addDice} ${step.initial ? "initial " : ""}damage`
      : "",
    step.addBonus ? `${String(step.addBonus)} to its number` : "",
    step.hitDice ? `${String(step.hitDice)} Hit Point Die` : "",
  ]
    .filter(Boolean)
    .join(" and ");
  if (step.at) {
    return `It adds ${adds} with a slot of level ${step.at.map((above) => String(level + above)).join(" and again ")}.`;
  }
  return `${step.every ? `Every ${String(step.every)} slot levels` : "Each slot level"} above ${String(level)} adds ${adds}.`;
}

function actionDetail(
  action: KnownAction,
  stats: Stats,
  access: ContentAccess,
): string {
  const source = contentText(
    access,
    itemUseOf(action.id) ??
      action.id.replace(/^[a-z]+:/, "").replace(/:free(?::[a-z0-9-]+)?$/, ""),
  );
  const upcast = action.upcast?.perSlotLevel;
  return [
    actionNumbers(action, stats),
    upcast && !("slotOnly" in upcast)
      ? upcastText(upcast, action.spellLevel ?? 0)
      : "",
    source?.text ?? "",
  ]
    .filter(Boolean)
    .join("\n\n");
}

// What each of the actions anyone can take does, shown under its option.
const TACTIC_DETAILS: Readonly<Record<string, string>> = {
  dash: "Gain extra movement equal to your Speed for the rest of this turn.",
  disengage:
    "Your movement doesn't provoke Opportunity Attacks for the rest of this turn.",
  dodge:
    "Until your next turn, attacks against you have Disadvantage and you have Advantage on Dexterity saving throws.",
  hide: "A Stealth check against DC 15. On a success you're Invisible until you attack, cast a spell or a foe finds you.",
  search:
    "A Perception check. Each hidden foe whose Stealth total it matches is found.",
  study:
    "A check to recall what you know about a creature. On a DC 15 success you learn its AC and what damage it resists.",
  help: "On a foe beside you, the next attack against it before your next turn has Advantage. On an ally, their next check has Advantage. On a dying ally beside you, a DC 10 Wisdom (Medicine) check makes them Stable.",
  grapple:
    "An Unarmed Strike. The target makes a Strength or Dexterity saving throw, and on a failure it's Grappled, with Speed 0, until it escapes.",
  shove:
    "An Unarmed Strike. The target makes a Strength or Dexterity saving throw, and on a failure it's pushed 5 feet away or knocked Prone.",
  ready:
    "Hold an attack. When a foe steps into your reach before your next turn, you attack it with your Reaction.",
  stand: "Standing up from Prone costs half your Speed.",
  offhand:
    "The extra attack of a second Light weapon, as a Bonus Action. It doesn't add your ability modifier to the damage.",
};

function tacticDetail(optionId: string): string | null {
  const kind = parseOption(optionId)[0]?.split(":")[1] ?? "";
  return TACTIC_DETAILS[kind] ?? null;
}

function groupOf(action: KnownAction | undefined): string {
  if (!action) return "Other";
  if (action.id.startsWith("item:")) return "Items";
  if (action.spellLevel === 0) return "Cantrips";
  if (action.spellLevel !== null) {
    return `Level ${String(action.spellLevel)} spells`;
  }
  return action.activation.resolution.kind === "attack" ? "Attacks" : "Other";
}

function optionGroups(
  decision: Decision,
  rawState: unknown,
  access: ContentAccess,
) {
  const state = parseState(rawState);
  const actor = state.actors[decision.actor];
  const plain = [
    {
      title: null,
      options: decision.options.map((option) => ({ ...option, detail: null })),
    },
  ];
  if (!state.combat || !actor) return plain;
  if (actor.source.kind === "character" && !actor.source.build) return plain;
  const stats = deriveStats(actor, access);
  const known = (id: string) =>
    stats.actions.find((item) => item.id === parseOption(id)[0]);
  if (!decision.options.some((option) => known(option.id))) return plain;
  // Only a full turn is grouped. A quick question, such as whether to cast Shield, stays a plain list.
  if (!decision.id.startsWith("dnd5.5e:turn:")) {
    return [
      {
        title: null,
        options: decision.options.map((option) => {
          const action = known(option.id);
          return {
            ...option,
            detail: action ? actionDetail(action, stats, access) : null,
          };
        }),
      },
    ];
  }
  const groups = new Map<
    string,
    { id: string; label: string; detail: string | null }[]
  >();
  for (const option of decision.options) {
    const action = known(option.id);
    // Dodge, Grapple and the rest have a tab of their own, and an off-hand attack goes with the attacks.
    const title = option.id.startsWith(OFFHAND)
      ? "Attacks"
      : isTactic(option.id)
        ? "Actions"
        : groupOf(action);
    groups.set(title, [
      ...(groups.get(title) ?? []),
      {
        ...option,
        detail: action
          ? actionDetail(action, stats, access)
          : tacticDetail(option.id),
      },
    ]);
  }
  const rank = (title: string): number =>
    title === "Attacks" ? 0 : title === "Other" ? 2 : 1;
  return [...groups]
    .map(([title, options]) => ({ title, options }))
    .sort(
      (a, b) =>
        rank(a.title) - rank(b.title) ||
        (a.title === "Cantrips"
          ? -1
          : b.title === "Cantrips"
            ? 1
            : a.title.localeCompare(b.title)),
    );
}

function actorOf(event: SystemEvent, rawState: unknown): string | null {
  // A fight starting or someone falling belongs to nobody in particular.
  if (!("payload" in event)) return null;
  const state = parseState(rawState);
  const reported =
    event.kind === "dnd5.5e:rollReported" && "payload" in event
      ? EVENT_SCHEMAS["dnd5.5e:rollReported"].parse(event.payload).actor
      : null;
  const id = reported ?? turnId(state.combat);
  return id ? (state.actors[id]?.name ?? null) : null;
}

// The names a token picture can be found by, best first: a monster's own name, or a character's
// species and class together, then each alone.
function looksOf(actor: Actor, access: ContentAccess): readonly string[] {
  const { source } = actor;
  if (source.kind === "monster") {
    return [nameOf(access, source.statBlockId), actor.name];
  }
  if (source.kind === "summon") return [nameOf(access, source.companion)];
  const build = source.build;
  const classId = build?.levels[0]?.classId;
  if (!build || !classId) return [];
  const species = nameOf(access, build.speciesId);
  const className = nameOf(access, classId);
  return [`${species} ${className}`, species, className];
}

function nameOf(access: ContentAccess, id: string): string {
  return NamedSchema.safeParse(access.content(id)).data?.name ?? id;
}

// "sleightOfHand" becomes "Sleight of Hand".
function skillName(skill: string): string {
  const spaced = skill.replace(/([A-Z])/g, " $1").replace(" Of ", " of ");
  return spaced.charAt(0).toUpperCase() + spaced.slice(1);
}

function hitDiceLeft(player: Actor, access: ContentAccess): string {
  const levels =
    player.source.kind === "character"
      ? (player.source.build?.levels ?? [])
      : [];
  const spent = player.resourcesSpent[HIT_DICE] ?? 0;
  // Dice are spent in level order, as core/rest.ts does.
  const dice = new Map<string, number>();
  for (const level of levels.slice(spent)) {
    const die = HitDieSchema.safeParse(access.content(level.classId)).data
      ?.hitDie;
    if (die) dice.set(die, (dice.get(die) ?? 0) + 1);
  }
  return (
    [...dice].map(([die, count]) => `${String(count)}${die}`).join(" + ") ||
    "none"
  );
}

function pips(left: number, max: number): string {
  return "●".repeat(Math.max(0, left)) + "○".repeat(Math.max(0, max - left));
}

// The short numbers for an action, next to its name.
function actionSummary(action: KnownAction, stats: Stats): string {
  const { resolution } = action.activation;
  switch (resolution.kind) {
    case "attack":
      return [
        signed(attackBonus(resolution, stats)),
        damageText(resolution.damage, stats),
      ]
        .filter(Boolean)
        .join(", ");
    case "save":
      return `DC ${String(
        action.spellLevel === null
          ? evaluateFormula(resolution.dc, stats)
          : spellSaveDc(stats),
      )} ${resolution.ability.toUpperCase()}`;
    case "automatic":
      return damageText(resolution.damage, stats);
  }
}

// Effects and concentration store ids such as "spell:srd52:spell/bless", which also name the content.
const ZONE_WORDS: Readonly<Record<string, string>> = {
  darkness: "magical darkness",
  fog: "a heavy cloud",
  thorns: "thorns",
  light: "bright light",
  dim: "dim light",
  sunlight: "sunlight",
};

// The lasting areas the party knows of: its own, and a foe's where the party sees the foe or the area's middle.
function areaViews(state: DndState, access: ContentAccess): AreaView[] {
  const sight = state.combat?.fog ? partySight(state, access) : null;
  return zonesOf(state, access).flatMap((zone) => {
    const owner = state.actors[zone.owner];
    if (!owner) return [];
    const foe = owner.side !== "party";
    if (
      foe &&
      sight &&
      !sight.foes.has(owner.id) &&
      !sight.squares.has(`${String(zone.at.x)},${String(zone.at.y)}`)
    ) {
      return [];
    }
    return [
      {
        key: `${zone.owner}|${zone.sourceId}|${zone.zone}|${String(zone.radius)}|${String(zone.part ?? "")}`,
        kind: zone.zone,
        x: zone.at.x,
        y: zone.at.y,
        reach: Math.floor(zone.radius / 5),
        // A foe's illusion the player hasn't seen through gives nothing away.
        name:
          zone.zone === "image" && foe && believes(zone, state, PLAYER_ACTOR)
            ? "something"
            : (zone.name ?? sourceName(access, zone.sourceId)),
        foe,
        ...(zone.blocks ? { blocks: [...zone.blocks] } : {}),
        ...(zone.walls ? { walls: zone.walls } : {}),
        ...(zone.shape && !zone.blocks
          ? { cells: [...squaresOf(zone, state)] }
          : {}),
      },
    ];
  });
}

function sourceName(access: ContentAccess, source: string): string {
  const tactic = tacticSourceName(source);
  if (tactic) return tactic;
  // A monster's aura or burst is named for its trait.
  const trait = /^(?:aura|burst):(.+)$/.exec(source)?.[1];
  if (trait) return trait;
  const id = source
    .replace(/^(spell|feature):/, "")
    .replace(/(?::(?:\d+|free|lethargy))+$/, "");
  const named = NamedSchema.safeParse(access.content(id));
  return named.success ? named.data.name : "an effect";
}

// Hiding reads as hidden rather than the Invisible condition it gives.
function conditionsOf(actor: Actor): string[] {
  return [
    ...new Set(
      actor.activeEffects.flatMap(({ modifier, sourceId }) => {
        if (modifier.kind === "tactic") return [TACTIC_WORDS[modifier.tactic]];
        return modifier.kind === "condition" && sourceId !== HIDE_SOURCE
          ? [modifier.condition]
          : [];
      }),
    ),
  ];
}

function statusOf(actor: Actor): string | null {
  if (isDead(actor)) return "dead";
  if (isStable(actor)) return "stable";
  return isDown(actor) ? "dying" : null;
}

function signed(value: number): string {
  return value < 0 ? String(value) : `+${String(value)}`;
}

// When a row's choice is offered: between a scene's choices outside a fight, and attuning only where the
// party could rest. Gear can also change during a rest.
const GEAR_HINT = "Change gear between choices, outside a fight";
const ATTUNE_HINT = "Attune where the party can rest";
const DRINK_HINT = "Drink between choices, or on your turn in a fight";
const FULL_HINT = "Already at full health";
const STUDY_HINT = "Study it where the party can rest";

// The player first, then the companions; none until the player has chosen a character.
// What the character carries, with a way to change it whenever the pending choice allows, such as on a rest.
// Only the player changes gear, so a companion's rows have no buttons at all.
function equipmentRows(
  actor: Actor,
  gold: number | null,
  stats: Stats,
  access: ContentAccess,
  capacity: number,
) {
  const worn = equipped(actor);
  const attuned = actor.attuned ?? [];
  const changes = actor.id === PLAYER_ACTOR;
  const items = [...new Set(actor.inventory)].flatMap((id) => {
    const parsed = ItemSchema.safeParse(access.content(id));
    if (!parsed.success) return [];
    const item = parsed.data;
    const count = actor.inventory.filter((other) => other === id).length;
    const wornCount = worn.filter((other) => other === id).length;
    const usable = canUse(item, stats, access);
    const wearable = usable || item.type === "weapon"; // any weapon can be swung
    const label =
      (count > 1 ? `${item.name} ×${String(count)}` : item.name) +
      (usable ? "" : " (can't use)");
    const detail = "text" in item && item.text ? { detail: item.text } : {};
    if (
      item.type === "weapon" ||
      item.type === "armor" ||
      item.type === "shield"
    ) {
      return [
        {
          label,
          looks: [id],
          value: wornCount === 0 ? "In pack" : "Equipped",
          // Putting on a spare comes first, as between choices. Untrained armor isn't offered, as it would only hinder.
          // A curse holds it, so it can't be stowed.
          ...(changes &&
          (wornCount > 0 || wearable) &&
          !(wornCount === count && boundTo(actor, id, access))
            ? {
                option:
                  // A spare of the armor or Shield worn would only change places with it (gear.ts).
                  wornCount < count &&
                  wearable &&
                  (item.type === "weapon" || wornCount === 0)
                    ? { id: `equip:${id}`, label: "Equip", hint: GEAR_HINT }
                    : { id: `stow:${id}`, label: "Stow", hint: GEAR_HINT },
              }
            : {}),
          ...detail,
        },
      ];
    }
    if (item.type === "magicItem" && item.attunement) {
      const on = attuned.includes(id);
      const held = on && boundTo(actor, id, access);
      return [
        {
          label,
          looks: [id],
          value: held ? "Attuned (cursed)" : on ? "Attuned" : "Not attuned",
          ...(changes && !held
            ? {
                option: on
                  ? {
                      id: `unattune:${id}`,
                      label: "End attunement",
                      hint: ATTUNE_HINT,
                    }
                  : {
                      id: `attune:${id}`,
                      label: "Attune",
                      hint: !canAttune(actor, item, stats)
                        ? `Requires attunement by ${item.attunementBy ?? "another"}`
                        : attuned.length < attunementLimit(stats)
                          ? ATTUNE_HINT
                          : `Already attuned to ${String(attunementLimit(stats))} items`,
                    },
              }
            : {}),
          ...detail,
        },
      ];
    }
    return [
      {
        label,
        looks: [id],
        value: "",
        ...(changes && itemHealing(item)
          ? {
              option: {
                id: `drink:${id}`,
                label: "Drink",
                hint: actor.hp >= stats.maxHp ? FULL_HINT : DRINK_HINT,
              },
            }
          : changes &&
              item.type === "magicItem" &&
              item.study &&
              item.study.ability !== "any"
            ? {
                option: { id: `study:${id}`, label: "Study", hint: STUDY_HINT },
              }
            : {}),
        ...detail,
      },
    ];
  });
  return [
    ...(gold === null
      ? []
      : [{ label: "Gold", value: coins(gold), looks: ["coins"] }]),
    carryRow(carriedWeight(actor, access), capacity),
    ...(attuned.length > 0 ||
    actor.inventory.some((id) => {
      const parsed = ItemSchema.safeParse(access.content(id));
      return (
        parsed.success &&
        "attunement" in parsed.data &&
        parsed.data.attunement === true
      );
    })
      ? [
          {
            label: "Attunement",
            value: `${String(attuned.length)} of ${String(attunementLimit(stats))}`,
          },
        ]
      : []),
    ...items,
  ];
}

// The weight carried against what Strength allows, and what going over does to Speed.
function carryRow(carried: number, capacity: number) {
  const pounds = (weight: number): string =>
    String(Math.round(weight * 10) / 10);
  return {
    label: "Carrying",
    value: `${pounds(carried)} of ${pounds(capacity)} lb`,
    ...(carried > capacity * 2
      ? { note: "Too heavy to move" }
      : carried > capacity
        ? { note: "Over capacity: Speed 5 feet" }
        : {}),
  };
}

function sheets(rawState: unknown, access: ContentAccess, here?: SceneHere) {
  const state = parseState(rawState);
  const { actors, gold } = state;
  // What can be used between fights now (camp.ts): the player's own from its spell or feature's row, and the
  // companions' from the player's sheet, as only the player's sheet answers.
  const between = sceneCastActions(state, access, here);
  const uses = sceneGearActions(state, access).filter(({ effect }) =>
    ["dnd5.5e:coat", "dnd5.5e:storeSpell", "dnd5.5e:pickItemSkill"].includes(
      effect,
    ),
  );
  const casts = new Set(between.map(({ id }) => id));
  const companions = between.filter(({ args }) => args.caster !== PLAYER_ACTOR);
  // A spell's row casts it with its lowest slot, so the player's higher slots get rows of their own.
  const upcasts = between.filter(
    ({ args }) => args.caster === PLAYER_ACTOR && args.slot !== undefined,
  );
  const player = actors[PLAYER_ACTOR];
  if (player?.source.kind !== "character" || !player.source.build) return [];
  // A ritual cast from the list without being prepared, as Ritual Adept's, has no spell row of its own.
  const own = new Set(deriveStats(player, access).actions.map(({ id }) => id));
  const rituals = between.filter(
    ({ args }) =>
      args.caster === PLAYER_ACTOR &&
      args.slot === undefined &&
      !own.has(String(args.action)),
  );
  return [
    player,
    ...Object.values(actors).filter((actor) => actor.id !== PLAYER_ACTOR),
  ].flatMap((actor) =>
    actor.side === "party" &&
    actor.source.kind === "character" &&
    actor.source.build
      ? [
          sheetOf(
            actor,
            actor.source.build,
            access,
            actor.id === PLAYER_ACTOR ? (gold ?? 0) : null,
            casts,
            actor.id === PLAYER_ACTOR ? companions : [],
            actor.id === PLAYER_ACTOR ? upcasts : [],
            actor.id === PLAYER_ACTOR ? uses : [],
            actor.id === PLAYER_ACTOR ? rituals : [],
            actor.id === PLAYER_ACTOR ? sceneSwapActions(state, access) : [],
          ),
        ]
      : [],
  );
}

function sheetOf(
  player: Actor,
  build: CharacterBuild,
  access: ContentAccess,
  gold: number | null, // the party's, shown on the player's sheet
  casts: ReadonlySet<string> = new Set(), // scene actions using a spell or feature between fights
  companions: readonly SceneAction[] = [], // the companions' ones, on the player's sheet
  upcasts: readonly SceneAction[] = [], // the player's own with a higher slot
  uses: readonly SceneAction[] = [], // items used between choices, on the player's sheet
  rituals: readonly SceneAction[] = [], // rituals cast from the list without being prepared
  swaps: readonly SceneAction[] = [], // picks the player can change or make between scenes (core/swap.ts)
) {
  const stats = deriveStats(player, access);
  const subclasses = build.levels
    .flatMap((level) => level.answers)
    .flatMap((answer) => (answer.kind === "subclass" ? answer.values : []))
    .map((id) => nameOf(access, id));
  const classes = Object.entries(stats.classLevels)
    .map(([id, level]) => `${nameOf(access, id)} ${String(level)}`)
    .join(" / ");
  const effects = [
    ...new Set(
      player.activeEffects
        .filter(
          ({ modifier }) =>
            modifier.kind !== "condition" && modifier.kind !== "tactic",
        )
        .map(({ sourceId }) => sourceName(access, sourceId)),
    ),
  ];
  const status = statusOf(player);
  const perception =
    10 + checkBonus(stats, player, { ability: "wis", skill: "perception" });
  const spells = stats.actions.filter((action) => action.spellLevel !== null);
  const actionRow = (action: KnownAction) => {
    const cast = castId(player.id, action.id);
    return {
      label: action.name,
      value: actionSummary(action, stats),
      detail: actionDetail(action, stats, access),
      ...(casts.has(cast)
        ? {
            option: {
              id: cast,
              label: action.spellLevel === null ? "Use" : "Cast",
            },
          }
        : {}),
    };
  };
  const casting = stats.spellAbility
    ? [
        { label: "Ability", value: ABILITY_NAMES[stats.spellAbility] },
        { label: "Save DC", value: String(spellSaveDc(stats)) },
        {
          label: "Attack",
          value: signed(
            stats.proficiency +
              spellModifier(stats) +
              stats.itemBonuses.spellAttack,
          ),
        },
      ]
    : [];
  // Each level's slots left, such as "●●○", from level 1; null for a level with none.
  const slots = stats.slots.map((max, index) => {
    const spent = player.resourcesSpent[`slot:${String(index + 1)}`] ?? 0;
    return stats.spellAbility && max > 0 ? pips(max - spent, max) : null;
  });
  const fields = [
    { label: "Class and level", value: classes },
    ...(subclasses.length > 0
      ? [{ label: "Subclass", value: subclasses.join(", ") }]
      : []),
    { label: "Species", value: nameOf(access, build.speciesId) },
    { label: "Background", value: nameOf(access, build.backgroundId) },
    { label: "Experience", value: `${String(player.xp ?? 0)} XP` },
  ];
  const spellLevels = Array.from({ length: 10 }, (_, level) => ({
    level,
    slots: level === 0 ? null : (slots[level - 1] ?? null),
    max: level === 0 || !stats.spellAbility ? 0 : (stats.slots[level - 1] ?? 0),
    left:
      level === 0 || !stats.spellAbility
        ? 0
        : (stats.slots[level - 1] ?? 0) -
          (player.resourcesSpent[`slot:${String(level)}`] ?? 0),
    spells: spells
      .filter((action) => action.spellLevel === level)
      .map((action) => ({
        label: action.name,
        value: actionSummary(action, stats),
      })),
  }));
  const sheet = {
    id: player.id,
    title: player.name,
    level: stats.level,
    kind: `${nameOf(access, build.speciesId)} ${Object.keys(stats.classLevels)
      .map((id) => nameOf(access, id))
      .join(" / ")}`,
    subtitle: [
      `${nameOf(access, build.speciesId)} ${classes}`,
      ...(subclasses.length > 0 ? [subclasses.join(", ")] : []),
      nameOf(access, build.backgroundId),
      `Level ${String(stats.level)}, ${String(player.xp ?? 0)} XP`,
    ].join(" · "),
    summary: [
      {
        label: "HP",
        value: `${String(player.hp)}/${String(stats.maxHp)}`,
        meter: stats.maxHp > 0 ? player.hp / stats.maxHp : 0,
      },
      { label: "AC", value: String(stats.ac) },
    ],
    tags: [
      ...(status ? [status] : []),
      ...conditionsOf(player),
      ...(player.exhaustion > 0
        ? [`exhaustion ${String(player.exhaustion)}`]
        : []),
      ...(player.concentratingOn
        ? [`concentrating on ${sourceName(access, player.concentratingOn)}`]
        : []),
      ...effects,
    ],
    sections: [
      {
        title: "Combat",
        layout: "boxes" as const,
        pinned: true,
        rows: [
          { label: "Armor Class", value: String(stats.ac) },
          {
            label: "Hit Points",
            value: String(player.hp),
            note:
              `of ${String(stats.maxHp)}` +
              (player.tempHp > 0 ? `, +${String(player.tempHp)} temp` : ""),
          },
          { label: "Speed", value: String(stats.speed), note: "feet" },
          { label: "Initiative", value: signed(stats.initiative) },
          { label: "Proficiency", value: signed(stats.proficiency) },
          {
            label: "Hit Dice",
            value: hitDiceLeft(player, access),
            note: `of ${String(stats.level)}`,
          },
        ],
      },
      // Near the top, so what the party carries and its gold are found without scrolling.
      {
        title: "Equipment",
        rows: equipmentRows(
          player,
          gold,
          stats,
          access,
          carryingCapacity(
            stats.abilities.str,
            SpeciesSchema.parse(access.content(build.speciesId)).size,
            stats.passives.some(({ kind }) => kind === "powerfulBuild"),
          ),
        ),
      },
      // Oils applied, spells stored in an item and an item's skill picked, between a scene's choices (gear.ts).
      ...(uses.length > 0
        ? [
            {
              title: "Item uses",
              rows: uses.map(({ id, label }) => ({
                label,
                value: "",
                option: { id, label: "Use", hint: GEAR_HINT },
              })),
            },
          ]
        : []),
      {
        title: "Rituals",
        rows: rituals.map(({ id, label }) => ({
          label,
          value: "",
          option: { id, label: "Cast" },
        })),
      },
      {
        title: "Higher slots",
        rows: upcasts.map(({ id, label }) => ({
          label,
          value: "",
          option: { id, label: "Cast" },
        })),
      },
      {
        title: "Companions' help",
        rows: companions.map(({ id, label }) => ({
          label,
          value: "",
          option: { id, label: "Use" },
        })),
      },
      {
        title: "Abilities",
        layout: "boxes" as const,
        pinned: true,
        rows: ABILITIES.map((ability) => ({
          label: ability.toUpperCase(),
          value: signed(modifierFor(stats, ability)),
          note: String(stats.abilities[ability]),
        })),
      },
      {
        title: "Saving throws",
        layout: "marks" as const,
        mark: "proficient",
        rows: ABILITIES.map((ability) => ({
          label: ABILITY_NAMES[ability],
          value: signed(saveBonus(stats, ability)),
          marked: stats.savingThrows.includes(ability),
        })),
      },
      {
        title: "Skills",
        layout: "marks" as const,
        mark: "proficient",
        rows: [
          ...Object.entries(SKILL_ABILITIES).map(([skill, ability]) => ({
            label: skillName(skill),
            value: signed(
              checkBonus(stats, player, { ability, skill: skill as Skill }),
            ),
            note: ability.toUpperCase(),
            marked: stats.skills.includes(skill as Skill),
          })),
        ],
      },
      {
        title: "Senses",
        rows: [{ label: "Passive Perception", value: String(perception) }],
      },
      {
        title: "Attacks and actions",
        pinned: true,
        // A use taken on its own, such as Lucky's against an attack, is left out beside the one the player takes.
        rows: stats.actions
          .filter((action) => action.spellLevel === null)
          .filter(
            (action, _, all) =>
              !action.activation.trigger ||
              !all.some(
                (other) =>
                  other.name === action.name && !other.activation.trigger,
              ),
          )
          .map(actionRow),
      },
      {
        title: "Spellcasting",
        pinned: true,
        rows: [
          ...casting,
          ...slots.flatMap((left, index) =>
            left
              ? [{ label: `Level ${String(index + 1)} slots`, value: left }]
              : [],
          ),
        ],
      },
      {
        title: "Cantrips",
        rows: spells.filter((action) => action.spellLevel === 0).map(actionRow),
      },
      {
        title: "Spells",
        rows: spells
          .filter((action) => (action.spellLevel ?? 0) > 0)
          .map((action) => ({
            ...actionRow(action),
            label: `${action.name} (${String(action.spellLevel)})`,
          })),
      },
      {
        title: "Features",
        rows: stats.features.flatMap((id) => {
          const feature = contentText(access, id);
          return feature
            ? [
                {
                  label: feature.name,
                  value: featureInPlay(access, id) ?? "",
                  detail: feature.text,
                },
              ]
            : [];
        }),
      },
      // Picks to change after a rest, or to make between scenes, each answered from its row.
      {
        title: "Picks",
        rows: swaps.map((action) => ({
          label: action.label,
          value: "",
          option: {
            id: action.id,
            label: action.label.startsWith("Make") ? "Pick" : "Change",
          },
        })),
      },
      // Gifts, destinies and talents a story granted (#192).
      {
        title: "Granted",
        rows: (player.granted ?? []).flatMap((id) => {
          const option = contentText(access, id);
          return option
            ? [{ label: option.name, value: "", detail: option.text }]
            : [];
        }),
      },
    ],
  };
  const purse = Math.round((gold ?? 0) * 100); // in copper, as coins() counts it
  const vitals = {
    ac: String(stats.ac),
    initiative: signed(stats.initiative),
    speed: String(stats.speed),
    proficiency: signed(stats.proficiency),
    inspiration: player.heroicInspiration,
    hp: String(player.hp),
    maxHp: String(stats.maxHp),
    tempHp: player.tempHp > 0 ? String(player.tempHp) : "",
    hitDice: hitDiceLeft(player, access),
    hitDiceOf: String(stats.level),
    deathSaves: player.deathSaves,
    coins: {
      gp: Math.floor(purse / 100),
      sp: Math.floor(purse / 10) % 10,
      cp: purse % 10,
    },
    passivePerception: String(perception),
  };
  const printCasting =
    casting.length > 0
      ? [{ label: "Spellcasting class", value: classes }, ...casting]
      : [];
  return {
    ...sheet,
    print: printSheet(
      sheet.sections,
      fields,
      vitals,
      printCasting,
      spellLevels,
    ),
    form: officialSheet(
      player.name,
      sheet.sections,
      fields,
      vitals,
      printCasting,
      spellLevels,
    ),
  };
}

// A save from before its encounter had a battle map stored no picture. The encounter's map stands in,
// only on the same squares, so the tokens still sit where the fight put them. Nothing stored changes.
function fightMap(
  combat: NonNullable<DndState["combat"]>,
  encounter: ((id: string) => unknown) | undefined,
): FightMap | null {
  if (combat.map) return combat.map;
  const found = EncounterSchema.safeParse(encounter?.(combat.encounter));
  const battlemap = found.success ? found.data.battlemap : undefined;
  if (
    !battlemap ||
    battlemap.columns !== combat.grid?.width ||
    battlemap.rows !== combat.grid.height
  )
    return null;
  const { image, imageWidth, imageHeight, crop } = battlemap;
  return { image, imageWidth, imageHeight, crop };
}

function combat(
  rawState: unknown,
  access: ContentAccess,
  encounter?: (id: string) => unknown,
) {
  const state = parseState(rawState);
  if (!state.combat) return null;
  const { round } = state.combat;
  const acting = turnId(state.combat);
  // The foes the party can't see now are left out: off the board, out of the turn order and unweighed.
  const order = state.combat.order.filter(
    (id) => !unseenFoe(state, id, access),
  );
  const revealed = revealedSquares(state);
  // Where the player can walk this turn, so the board can move them with one click.
  const player = state.actors[PLAYER_ACTOR];
  // Only onto squares the party has seen, so the shading doesn't trace what's still in the fog.
  const moves =
    player && acting === PLAYER_ACTOR
      ? moveSquares(player, state, deriveStats(player, access), access).flatMap(
          ({ square, feet, path }) =>
            revealed && !revealed.has(squareKey(square))
              ? []
              : [
                  {
                    ...square,
                    feet,
                    path: path.map(({ x, y }) => [x, y] as const),
                    provokes: provokers(player, square, state, access).filter(
                      ({ foe }) => !unseenFoe(state, foe.id, access),
                    ).length,
                  },
                ],
        )
      : [];
  // How far each creature's melee reaches, for shading the squares it threatens.
  const reach = Object.fromEntries(
    order.flatMap((id) => {
      const actor = state.actors[id];
      const feet = actor && !isDown(actor) ? meleeReachOf(actor, access) : null;
      return feet === null ? [] : [[id, feet]];
    }),
  );
  // The cover each creature has against the player, for the shield shown while picking a target.
  const cover = Object.fromEntries(
    order.flatMap((id) => {
      const actor = state.actors[id];
      const bonus =
        player && actor && id !== PLAYER_ACTOR
          ? coverBonus(
              coverFor(state, player.position, actor, [PLAYER_ACTOR], access),
            )
          : 0;
      return bonus > 0 ? [[id, bonus]] : [];
    }),
  );
  // Each of the player's area actions, by id, so the board can outline where it lands with the rules' own geometry.
  const shapes = Object.fromEntries(
    player && acting === PLAYER_ACTOR
      ? deriveStats(player, access).actions.flatMap((action) => {
          const { targeting } = action.activation;
          return "area" in targeting ? [[action.id, targeting]] : [];
        })
      : [],
  );
  // A rider shares its mount's square, so its token says so.
  const riding = (actor: Actor): string[] => {
    const mount = state.actors[mountOf(actor) ?? ""];
    return mount ? [`riding ${mount.name}`] : [];
  };
  // The conditions shown on a creature, with what's left of a legendary resistance.
  const conditionsHere = (actor: Actor): string[] => [
    ...conditionsOf(actor),
    ...riding(actor),
    ...(legendOf(actor, access).legendaryResistance
      ? [
          `Legendary Resistance (${String(resistancesLeft(actor, access, state))} left)`,
        ]
      : []),
  ];
  return {
    title: `Initiative, round ${String(round)}`,
    listName: "Turn order and conditions",
    board: {
      moves,
      reach,
      shapes,
      cover,
      terrain: state.combat.terrain ?? null,
      areas: areaViews(state, access),
      map: fightMap(state.combat, encounter),
      fog: revealed && {
        revealed: [...revealed],
        seen: [...partySight(state, access).squares],
      },
      vitals: Object.fromEntries(
        order.flatMap((id) => {
          const actor = state.actors[id];
          return actor
            ? [
                [
                  id,
                  {
                    hp: actor.hp,
                    maxHp: deriveStats(actor, access).maxHp,
                    conditions: conditionsHere(actor),
                  },
                ],
              ]
            : [];
        }),
      ),
    } satisfies BoardExtra,
    combatants: order.flatMap((id) => {
      const actor = state.actors[id];
      if (!actor) return [];
      const status = statusOf(actor);
      return [
        {
          id,
          name: actor.name,
          side: actor.side === "party" ? "Ally" : "Enemy",
          active: id === acting,
          // A foe's hit points are the DM's to know, so the player sees how hurt it looks.
          details: [
            actor.side === "party"
              ? `HP ${String(actor.hp)} of ${String(deriveStats(actor, access).maxHp)}`
              : wounds(actor.hp, deriveStats(actor, access).maxHp),
            ...(actor.tempHp > 0 && actor.side === "party"
              ? [`${String(actor.tempHp)} temp HP`]
              : []),
            ...(status ? [status] : []),
            ...conditionsHere(actor),
            ...(actor.concentratingOn
              ? [
                  `concentrating on ${sourceName(access, actor.concentratingOn)}`,
                ]
              : []),
          ],
          status,
          monster:
            actor.source.kind === "monster"
              ? (NamedSchema.safeParse(access.content(actor.source.statBlockId))
                  .data?.name ?? null)
              : null,
          ...(actor.source.kind === "monster"
            ? { source: actor.source.statBlockId }
            : {}),
          looks: looksOf(actor, access),
        },
      ];
    }),
  };
}

function describeRoll(
  state: DndState,
  event: z.infer<(typeof EVENT_SCHEMAS)["dnd5.5e:rollReported"]>,
): string {
  const { actor, against, label, natural, total, target, success } = event;
  const rolled = `rolled ${String(natural)}, total ${String(total)}`;
  if (against === "check") {
    return `${label[0]?.toUpperCase() ?? ""}${label.slice(1)} check: ${rolled} against DC ${String(target)}, ${success ? "success" : "failure"}.`;
  }
  const attacker = state.actors[actor]?.name ?? actor;
  const defender = state.actors[against]?.name ?? against;
  return `${attacker} uses ${label} on ${defender}: ${rolled} against AC ${String(target)}, ${success ? "hit" : "miss"}.`;
}

// "14 + 5 = 19 vs AC 15": the die, what was added, and what it had to reach.
function rollMath(natural: number, total: number, against: string): string {
  const bonus = total - natural;
  const added =
    bonus === 0
      ? String(natural)
      : `${String(natural)} ${bonus > 0 ? "+" : "−"} ${String(Math.abs(bonus))} = ${String(total)}`;
  return `${added} vs ${against}`;
}

// One line of the roll history, from the state just before the event.
function roll(
  event: SystemEvent,
  rawState: unknown,
): {
  readonly actor: string;
  readonly label: string;
  readonly math: string;
  readonly success: boolean | null;
} | null {
  if (!("payload" in event)) return null;
  // Parsed only for a roll, since most events roll nothing and a loaded game asks of every one.
  const name = (id: string): string =>
    parseState(rawState).actors[id]?.name ?? id;
  switch (event.kind) {
    case "dnd5.5e:rollReported": {
      const data = EVENT_SCHEMAS["dnd5.5e:rollReported"].parse(event.payload);
      if (data.against === "check") {
        const what =
          data.label in ABILITY_NAMES
            ? ABILITY_NAMES[data.label as keyof typeof ABILITY_NAMES]
            : skillName(data.label);
        return {
          actor: name(data.actor),
          label: `${what} check`,
          math: rollMath(data.natural, data.total, `DC ${String(data.target)}`),
          success: data.success,
        };
      }
      // A natural 1 or 20 decides an attack whatever the total, so the line says why.
      const natural =
        data.natural === 20 || data.natural === 1
          ? `, natural ${String(data.natural)}`
          : "";
      return {
        actor: name(data.actor),
        label: `${data.label} → ${name(data.against)}`,
        math: `${rollMath(data.natural, data.total, `AC ${String(data.target)}`)}${natural}`,
        success: data.success,
      };
    }
    case "dnd5.5e:saveRolled": {
      const data = EVENT_SCHEMAS["dnd5.5e:saveRolled"].parse(event.payload);
      return {
        actor: name(data.actor),
        label: `${ABILITY_NAMES[data.ability]} save`,
        math: rollMath(data.natural, data.total, `DC ${String(data.dc)}`),
        success: data.success,
      };
    }
    case "dnd5.5e:deathSaveRolled": {
      const data = EVENT_SCHEMAS["dnd5.5e:deathSaveRolled"].parse(
        event.payload,
      );
      const counts = data.counts ?? data.natural;
      const total = data.total ?? counts;
      return {
        actor: name(data.actor),
        label: "Death save",
        math: `${String(total)} vs 10`,
        success: deathSaveOutcome(counts, total).success,
      };
    }
    case "dnd5.5e:damaged": {
      const data = EVENT_SCHEMAS["dnd5.5e:damaged"].parse(event.payload);
      return {
        actor: name(data.actor),
        label: "Damage taken",
        math: `${String(data.amount)} ${data.type}${data.critical ? ", critical hit" : ""}`,
        success: null,
      };
    }
    default:
      return null;
  }
}

function describe(
  event: SystemEvent,
  rawState: unknown,
  access: ContentAccess,
): string | null {
  const state = parseState(rawState);
  // The party doesn't hear about a foe it can't see, unless it does something to one of them.
  const unseen = (id: string): boolean => unseenFoe(state, id, access);
  const name = (id: string): string =>
    unseen(id) ? "Something unseen" : (state.actors[id]?.name ?? id);
  const about =
    "actor" in event
      ? event.actor
      : "payload" in event && typeof event.payload.actor === "string"
        ? event.payload.actor
        : null;
  const against =
    "payload" in event && typeof event.payload.against === "string"
      ? event.payload.against
      : null;
  if (
    about !== null &&
    unseen(about) &&
    state.actors[against ?? ""]?.side !== "party"
  )
    return null;
  if (!("payload" in event)) {
    switch (event.kind) {
      case "encounterStarted":
        return "A fight breaks out!";
      case "encounterEnded":
        return event.outcome === "flee"
          ? "You get away."
          : event.outcome === "defeat"
            ? "The fight is lost."
            : "The fight is over.";
      case "clueRevealed":
        return event.text;
      case "actorDowned":
        return `${name(event.actor)} is down!`;
      case "actorDefeated":
        return `${name(event.actor)} is defeated.`;
      case "partyDefeated":
        return "The fight is lost.";
      // Told here rather than at characterAdvanced, so the shell can mark the engine's own event.
      case "levelGained": {
        const actor = state.actors[event.actor];
        const levels =
          actor?.source.kind === "character"
            ? (actor.source.build?.levels.length ?? null)
            : null;
        return `${name(event.actor)} reaches ${levels === null ? "a new level" : `level ${String(levels)}`}, with ${String(actor?.hp ?? 0)} HP.`;
      }
      default:
        return null;
    }
  }
  const { payload } = event;
  switch (event.kind) {
    case "dnd5.5e:characterChosen": {
      const { name: chosen, build } =
        EVENT_SCHEMAS["dnd5.5e:characterChosen"].parse(payload);
      const kind = `${nameOf(access, build.speciesId)} ${nameOf(access, build.levels[0]?.classId ?? "")}`;
      // A character named for what it is reads "the Human Fighter"; one with its own name says what it is.
      return chosen === kind
        ? `You are playing the ${chosen}.`
        : `You are playing ${chosen}, ${/^[AEIOU]/i.test(kind) ? "an" : "a"} ${kind}.`;
    }
    case "dnd5.5e:characterAdvanced":
      return null; // the levelGained after it says so
    case "dnd5.5e:xpAwarded": {
      const data = EVENT_SCHEMAS["dnd5.5e:xpAwarded"].parse(payload);
      return `The party earns ${String(data.amount)} XP.`;
    }
    case "dnd5.5e:rested": {
      const data = EVENT_SCHEMAS["dnd5.5e:rested"].parse(payload);
      return `${name(data.actor)} finishes a ${data.rest} rest.`;
    }
    case "dnd5.5e:obstacleCleared": {
      const data = EVENT_SCHEMAS["dnd5.5e:obstacleCleared"].parse(payload);
      return data.source
        ? `${name(data.actor)} gets past it with ${sourceName(access, data.source)}.`
        : `${name(data.actor)} gets past it.`;
    }
    case "dnd5.5e:deceptionSensed": {
      const data = EVENT_SCHEMAS["dnd5.5e:deceptionSensed"].parse(payload);
      return data.count === 0
        ? `${name(data.actor)} senses nothing trying to fool it nearby.`
        : `${name(data.actor)} senses ${String(data.count)} ${data.count === 1 ? "thing" : "things"} trying to fool it nearby.`;
    }
    case "dnd5.5e:toolMissing": {
      const data = EVENT_SCHEMAS["dnd5.5e:toolMissing"].parse(payload);
      return `${name(data.actor)} has no ${nameOf(access, data.tool)} to do it with.`;
    }
    case "dnd5.5e:rollReported":
      return describeRoll(
        state,
        EVENT_SCHEMAS["dnd5.5e:rollReported"].parse(payload),
      );
    case "dnd5.5e:resourceSpent": {
      // Spells that never roll have no other line saying who cast them.
      const data = EVENT_SCHEMAS["dnd5.5e:resourceSpent"].parse(payload);
      const slot = /^slot:(\d+)$/.exec(data.resource)?.[1];
      if (slot) return `${name(data.actor)} spends a level ${slot} spell slot.`;
      return data.resource === HIT_DICE
        ? `${name(data.actor)} spends a Hit Die.`
        : `${name(data.actor)} uses ${data.resource.replace(/[-_:]/g, " ")}.`;
    }
    case "dnd5.5e:damaged": {
      const data = EVENT_SCHEMAS["dnd5.5e:damaged"].parse(payload);
      return `${name(data.actor)} takes ${String(data.amount)} ${data.type} damage${data.critical ? " from a critical hit" : ""}.`;
    }
    case "dnd5.5e:healed": {
      const data = EVENT_SCHEMAS["dnd5.5e:healed"].parse(payload);
      return `${name(data.actor)} regains ${String(data.amount)} HP.`;
    }
    case "dnd5.5e:tempHpGained": {
      const data = EVENT_SCHEMAS["dnd5.5e:tempHpGained"].parse(payload);
      return `${name(data.actor)} gains ${String(data.amount)} temporary HP.`;
    }
    case "dnd5.5e:dieRolled": {
      const data = EVENT_SCHEMAS["dnd5.5e:dieRolled"].parse(payload);
      return `${name(data.actor)} rolls ${String(data.rolled)} on a d${String(data.die)} for ${data.label}.`;
    }
    case "dnd5.5e:turnRepeated": {
      const data = EVENT_SCHEMAS["dnd5.5e:turnRepeated"].parse(payload);
      return `Time stands still: ${name(data.actor)} takes another turn.`;
    }
    case "dnd5.5e:budgetSpent": {
      // A reaction taken on its own, as Interception is, says which it was.
      const data = EVENT_SCHEMAS["dnd5.5e:budgetSpent"].parse(payload);
      return data.label ? `${name(data.actor)} uses ${data.label}.` : null;
    }
    case "dnd5.5e:effectAdded": {
      const { actor, effect } =
        EVENT_SCHEMAS["dnd5.5e:effectAdded"].parse(payload);
      if (effect.modifier.kind === "tactic") {
        return `${name(actor)} is ${TACTIC_WORDS[effect.modifier.tactic]}.`;
      }
      if (effect.sourceId === HIDE_SOURCE) return null; // the hidden line says it
      if (effect.modifier.kind === "form") {
        return `${name(actor)} turns into ${sourceName(access, effect.modifier.monster)}.`;
      }
      if (effect.modifier.kind === "shape") {
        return `${name(actor)} takes its ${effect.modifier.shape} shape.`;
      }
      if (effect.modifier.kind === "zone") {
        const { zone, radius } = effect.modifier;
        const what = sourceName(access, effect.sourceId);
        const feet = `${String(radius)}-foot radius`;
        if (zone === "wall") return `${what} raises a wall round a ${feet}.`;
        return zone === "area"
          ? `${what} takes hold in a ${feet}.`
          : `${what} fills a ${feet} with ${ZONE_WORDS[zone]}.`;
      }
      if (effect.modifier.kind === "lethargy") return null; // its own line comes when Haste ends
      if (effect.modifier.kind === "areaImmunity") {
        return `${name(actor)} can't be affected by ${sourceName(access, effect.sourceId)} again.`;
      }
      return effect.modifier.kind === "condition"
        ? `${name(actor)} is ${effect.modifier.condition}.`
        : `${name(actor)} is affected by ${sourceName(access, effect.sourceId)}.`;
    }
    case "dnd5.5e:saveReported": {
      const data = EVENT_SCHEMAS["dnd5.5e:saveReported"].parse(payload);
      return `${name(data.actor)} ${data.success ? "resists" : "fails to resist"} ${data.label} (DC ${String(data.dc)} ${ABILITY_NAMES[data.ability]} save).`;
    }
    case "dnd5.5e:effectEnded": {
      const data = EVENT_SCHEMAS["dnd5.5e:effectEnded"].parse(payload);
      return data.sourceId === SHAPE
        ? `${name(data.actor)} returns to its true shape.`
        : `${sourceName(access, data.sourceId)} ends on ${name(data.actor)}.`;
    }
    case "dnd5.5e:exhaustionChanged": {
      const data = EVENT_SCHEMAS["dnd5.5e:exhaustionChanged"].parse(payload);
      const levels = Math.abs(data.levels);
      return `${name(data.actor)} ${data.levels > 0 ? "gains" : "loses"} ${String(levels)} level${levels === 1 ? "" : "s"} of Exhaustion.`;
    }
    case "dnd5.5e:exhaustedToDeath":
      return `${name(EVENT_SCHEMAS["dnd5.5e:exhaustedToDeath"].parse(payload).actor)} dies of Exhaustion.`;
    case "dnd5.5e:conditionRemoved": {
      const data = EVENT_SCHEMAS["dnd5.5e:conditionRemoved"].parse(payload);
      return `${name(data.actor)} is no longer ${data.condition}.`;
    }
    case "dnd5.5e:concentrationStarted": {
      const data = EVENT_SCHEMAS["dnd5.5e:concentrationStarted"].parse(payload);
      return `${name(data.actor)} is concentrating on ${sourceName(access, data.spell)}.`;
    }
    case "dnd5.5e:concentrationEnded": {
      const data = EVENT_SCHEMAS["dnd5.5e:concentrationEnded"].parse(payload);
      return `${name(data.actor)} stops concentrating.`;
    }
    case "dnd5.5e:deathSaveRolled": {
      const data = EVENT_SCHEMAS["dnd5.5e:deathSaveRolled"].parse(payload);
      return `${name(data.actor)} rolls a death saving throw: ${String(data.natural)}.`;
    }
    case "dnd5.5e:stabilized": {
      const data = EVENT_SCHEMAS["dnd5.5e:stabilized"].parse(payload);
      return `${name(data.actor)} is stable.`;
    }
    case "dnd5.5e:inspirationGranted": {
      const data = EVENT_SCHEMAS["dnd5.5e:inspirationGranted"].parse(payload);
      return `${name(data.actor)} gains Heroic Inspiration.`;
    }
    case "dnd5.5e:treasureFound": {
      const data = EVENT_SCHEMAS["dnd5.5e:treasureFound"].parse(payload);
      const found = foundText(data, access);
      return found.length > 0 ? `Found: ${found.join(", ")}.` : null;
    }
    case "dnd5.5e:itemUsed": {
      const data = EVENT_SCHEMAS["dnd5.5e:itemUsed"].parse(payload);
      const item = ItemSchema.safeParse(access.content(data.item)).data;
      const scroll = item?.type === "magicItem" && item.category === "scroll";
      return `${name(data.actor)} uses ${nameOf(access, data.item)}${scroll ? ", and it crumbles to dust" : ""}.`;
    }
    case "dnd5.5e:goldSpent": {
      const data = EVENT_SCHEMAS["dnd5.5e:goldSpent"].parse(payload);
      return `The party pays ${coins(data.gold)}.`;
    }
    case "dnd5.5e:traded": {
      const data = EVENT_SCHEMAS["dnd5.5e:traded"].parse(payload);
      return `${name(data.actor)} ${data.bought ? "buys" : "sells"} ${nameOf(access, data.item)} for ${coins(data.priceCp / 100)}.`;
    }
    case "dnd5.5e:gearChanged": {
      const data = EVENT_SCHEMAS["dnd5.5e:gearChanged"].parse(payload);
      return `${name(data.actor)} changes gear.`;
    }
    default:
      return null;
  }
}

// A gold coin with a rim and a crown mark, drawn rather than an emoji, which differs by OS.
const COIN_ICON =
  '<svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">' +
  '<circle cx="12" cy="12" r="10" fill="#b8862b"/>' +
  '<circle cx="12" cy="12" r="7.6" fill="#e2b546" stroke="#8a6014" stroke-width="1"/>' +
  '<path d="M8 15h8l1-6-3 2.4L12 8l-2 3.4L7 9z" fill="#8a6014"/></svg>';

// The moment treasure is found, shown as a card above its choices, with the purse it ends up in.
function card(decision: Decision, rawState: unknown, access: ContentAccess) {
  if (!decision.id.startsWith("dnd5.5e:found:")) return null;
  const found = LootSchema.safeParse(decision.resume.payload.found);
  return found.success
    ? {
        title: "Found",
        icon: COIN_ICON,
        lines: foundText(found.data, access),
        footer: `Purse: ${coins(parseState(rawState).gold ?? 0)}`,
        // Its picture: the first item found with art, or the coins.
        looks: [...found.data.items, ...(found.data.gold > 0 ? ["coins"] : [])],
      }
    : null;
}

function playerDied(rawState: unknown): boolean {
  const player = parseState(rawState).actors[PLAYER_ACTOR];
  return player !== undefined && isDead(player);
}

export const dndUi = {
  cue: (
    event: SystemEvent,
    before: unknown,
    after: unknown,
    access: ContentAccess,
  ) => dndCue(event, before, after, playing(after, access)),
  roll,
  systemId: "dnd5.5e",
  about: "Compatible with fifth edition.",
  sheets: (rawState: unknown, access: ContentAccess, here?: SceneHere) =>
    sheets(rawState, playing(rawState, access), here),
  combat: (
    rawState: unknown,
    access: ContentAccess,
    encounter?: (id: string) => unknown,
  ) => combat(rawState, playing(rawState, access), encounter),
  describe: (event: SystemEvent, rawState: unknown, access: ContentAccess) =>
    describe(event, rawState, playing(rawState, access)),
  actorOf,
  optionGroups: (
    decision: Decision,
    rawState: unknown,
    access: ContentAccess,
  ) => optionGroups(decision, rawState, playing(rawState, access)),
  card: (decision: Decision, rawState: unknown, access: ContentAccess) =>
    card(decision, rawState, playing(rawState, access)),
  shop: (decision: Decision, rawState: unknown, access: ContentAccess) =>
    shop(decision, rawState, playing(rawState, access)),
  creation: (decision: Decision, rawState: unknown, access: ContentAccess) =>
    sheetCreation(decision, rawState, playing(rawState, access)) ??
    creation(decision, rawState, playing(rawState, access)),
  playerDied,
  terms: GLOSSARY_TERMS,
};
