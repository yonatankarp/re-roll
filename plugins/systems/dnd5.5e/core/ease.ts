import { type ContentAccess, PLAYER_ACTOR, type SystemEvent } from "#sdk";
import { type DndState, dndEvent, NS } from "./state.ts";
import { deriveStats } from "./stats.ts";

// Normal and Hard ease off a run that's going badly, as a game master does with a party on its last legs: each
// fight that ends with the player having dropped below `target` of their Hit Points, or fled, or lost, lowers the
// run's ease, which scales the damage the party takes in the fights after it (worth.ts damageToPartyFor); fights
// the player comes through well bring it back up, never past 1. Story plays as it is.
// Measured with the smart bot over the book adventures on 2026-12-06 (20 games each, Normal): Deadfall's 65%
// defeats fell to 30% on one seed set but stayed at 65% on another, whose deaths came in single fights from full
// Hit Points, which the Normal cap of 0.7 (worth.ts MOST_PRESSURE) brought down instead. Also raising the damage after easy fights made
// swingy adventures far deadlier (Frozen Sick 35% to 60%) without lifting the gentle ones off 0%, so it never does.
export const EASE = { target: 0.5, rate: 1, least: 0.5 } as const;

export function easeOf(state: DndState): number {
  return (state.difficulty ?? "normal") === "story" ? 1 : (state.ease ?? 1);
}

// The run's ease after a fight that ends now, with `outcome` as the story records it.
export function easeEvents(
  state: DndState,
  access: ContentAccess,
  outcome?: "defeat" | "flee",
): SystemEvent[] {
  if ((state.difficulty ?? "normal") === "story") return [];
  const player = state.actors[PLAYER_ACTOR];
  if (!player) return [];
  const maxHp = deriveStats(player, {
    ...access,
    state,
  } as ContentAccess).maxHp;
  const lowest = Math.min(player.hp, state.combat?.lowest ?? player.hp);
  const left = outcome || maxHp <= 0 ? 0 : Math.max(0, lowest) / maxHp;
  const before = easeOf(state);
  const moved = before * Math.exp(EASE.rate * (left - EASE.target));
  const after =
    Math.round(1000 * Math.min(1, Math.max(EASE.least, moved))) / 1000;
  return after === before
    ? []
    : [dndEvent(`${NS}:easeChanged`, { ease: after })];
}
