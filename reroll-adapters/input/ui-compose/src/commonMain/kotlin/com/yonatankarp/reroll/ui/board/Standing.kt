package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The fighters of [after], the fight as an answer left it, as they stand while the answer's [cues] play, up to the one at
 * [playing], none before the first: each as it stood [before] the answer, its health, square, turn, conditions, the words
 * under it and whether it is dying, until a cue played changes it to what the cue tells, or, where the cue tells none, to how it stands after, its
 * words with it. A fighter down stands with none of its hit points left, and with no words where the fight after does not
 * show it down, as when the answer ended the fight. With no cues to play, or no fight before the answer, they stand as the
 * answer left them.
 */
internal fun standing(before: Combat?, after: Combat, cues: List<Cue>, playing: Int): List<Combat.Fighter> {
    if (before == null || cues.isEmpty()) return after.fighters
    val was = before.fighters.associateBy { it.id }
    val now = after.fighters.associateBy { it.id }
    val held = after.fighters.map { fighter -> was[fighter.id]?.let { fighter.standing(it.health, it.square, it.acting, it.conditions, it.details, it.dying) } ?: fighter }
    return cues.take(playing + 1).fold(held) { fighters, cue -> fighters.after(cue, now) }
}

/**
 * What the turn of the fighter acting has left while the answer's [cues] play, up to the one at [playing]: the turn of the
 * fight [before] the answer until a cue passes the turn, then the turn of the fight [after] it where the turn passed to
 * the fighter acting in it, and none while it is another's. With no cues to play, or no fight before, the answer's.
 */
internal fun turnStanding(before: Combat?, after: Combat, cues: List<Cue>, playing: Int): Combat.Turn? {
    if (before == null || cues.isEmpty()) return after.turn
    val passed = cues.take(playing + 1).filterIsInstance<Cue.Turned>().lastOrNull() ?: return before.turn
    return after.turn.takeIf { after.fighters.firstOrNull { it.acting }?.id == passed.fighter }
}

/** These fighters once [cue] has played, [now] being how each stands after the answer. */
private fun List<Combat.Fighter>.after(cue: Cue, now: Map<ActorId, Combat.Fighter>): List<Combat.Fighter> = when (cue) {
    is Cue.Hurt -> changing(cue.fighter) { it.standing(health = cue.health ?: now[it.id]?.health ?: it.health, details = now[it.id]?.details ?: it.details, dying = now[it.id]?.dying ?: it.dying) }
    is Cue.Healed -> changing(cue.fighter) { it.standing(health = cue.health ?: now[it.id]?.health ?: it.health, details = now[it.id]?.details ?: it.details, dying = now[it.id]?.dying ?: it.dying) }
    is Cue.Rose -> changing(cue.fighter) { it.standing(health = cue.health ?: now[it.id]?.health ?: it.health, details = now[it.id]?.details ?: it.details, dying = now[it.id]?.dying ?: it.dying) }
    // The words of a fighter down are the fight's after only where it shows it down; else there are none to give.
    is Cue.Down -> changing(cue.fighter) { fallen -> now[fallen.id].let { after -> fallen.standing(health = 0f, details = after?.takeIf { it.health == 0f }?.details.orEmpty(), dying = after?.dying == true) } }
    is Cue.Gained -> changing(cue.fighter) { it.standing(conditions = now[it.id]?.conditions ?: it.conditions, details = now[it.id]?.details ?: it.details) }
    is Cue.Moved -> changing(cue.fighter) { it.standing(square = cue.to) }
    is Cue.Turned -> map { it.standing(acting = it.id == cue.fighter) }
    is Cue.Rolled, is Cue.Lost, is Cue.Began, is Cue.Ended, is Cue.Cast, is Cue.Legendary, is Cue.LegendaryResistance, is Cue.Lair, is Cue.Resisted -> this
}

private fun List<Combat.Fighter>.changing(id: ActorId, change: (Combat.Fighter) -> Combat.Fighter) = map { if (it.id == id) change(it) else it }

/** This fighter standing with [health], on [square], [acting] or not, under [conditions], with the words [details], [dying] or not, and otherwise as it is. */
private fun Combat.Fighter.standing(
    health: Float? = this.health,
    square: Combat.Square? = this.square,
    acting: Boolean = this.acting,
    conditions: List<Combat.Condition> = this.conditions,
    details: List<String> = this.details,
    dying: Boolean = this.dying,
) = Combat.Fighter(
    id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot, chosen, health, conditions, kind, armour,
    // Dying only with none of its hit points left, though the fight after has it dying from a later blow.
    dying && (health ?: 0f) == 0f,
    strike,
    silhouette,
)
