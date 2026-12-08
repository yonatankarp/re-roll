package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * Where party member [actor] walks before acting: into reach of the attack worth clearly more (a fifth more) than any it
 * has from where it stands, as a player closes in with a sword rather than shooting from across the field. Of the
 * attacks worth that, the best first: the nearest square, by the shortest walk, it could make it from this turn; when
 * none is near enough, a step toward the best of them. Null when it stands beside a foe that is not Incapacitated (as
 * leaving would provoke), has no action left, or nothing is worth the walk.
 *
 * A melee attack hits from any square in its reach of the foe; a ranged one only where no foe that is not Incapacitated
 * stands within 5 feet, as it would have Disadvantage there. Neither through Total Cover.
 */
internal fun DndState.approach(actor: Actor, rulebook: Rulebook): Square? {
    val combat = combat ?: return null
    val positions = combat.placement.positions
    val here = positions[actor.id] ?: return null
    val known = knownBy(actor.side, rulebook)
    val foes = combat.order.map(actors::getValue)
        .filter { it.side != actor.side && !it.isDown && known(it) }
        .mapNotNull { foe -> positions[foe.id]?.let { foe to it } }
    val awake = foes.filter { (foe, _) -> !foe.isIncapacitated }
    if (awake.any { (_, at) -> here.feetTo(at) <= BESIDE } || !actor.budget.action) return null
    val judge = Judge(this, actor, rulebook)
    val attacks = actor.knownActions(rulebook).filter { it.cost == KnownAction.Cost.Action }.flatMap { action ->
        foes.map { (foe, at) -> Aim(foe, at, action, judge.attackWorth(actor, action.id, foe)) }
    }
    fun hitsFrom(square: Square, aim: Aim) =
        square.feetTo(aim.at) <= aim.action.attack.range.feet &&
            (aim.action.attack.range.isMelee || awake.none { (_, at) -> square.feetTo(at) <= BESIDE }) &&
            coverBetween(square, aim.at, setOf(actor.id, aim.foe.id)) != Cover.Total
    val now = attacks.filter { hitsFrom(here, it) }.fold(0.0) { most, aim -> maxOf(most, aim.worth) }
    val better = attacks.filter { it.worth > CLEARLY_MORE * now }.sortedByDescending { it.worth }
    val squares = actor.squaresToMove(this, rulebook).map { it.reach }.sortedBy { it.feet }
    better.firstNotNullOfOrNull { aim -> squares.firstOrNull { hitsFrom(it.square, aim) } }?.let { return it.square }
    val best = better.firstOrNull() ?: return null
    return stepToward(actor, rulebook, Toward(best.foe, best.action.attack.range.feet))
}

/** An attack a party member could make at a foe standing [at], and what it is worth. */
private class Aim(val foe: Actor, val at: Square, val action: KnownAction, val worth: Double)

private const val BESIDE = 5

private const val CLEARLY_MORE = 1.2
