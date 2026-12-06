package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.state.DndState

// How the rules play a monster's turn: simple, predictable rules, so a fight stays as hard as it is written.

/**
 * What the monster whose [turn] it is does with it:
 * - Prone, it stands up first.
 * - It attacks when it can: the foe not behind three-quarters cover before one that is, then the one with the fewest
 *   Hit Points, then with the attack whose Multiattack makes the most attacks, the first offered among equals.
 * - With nothing to attack and its action left, it moves when a step brings it nearer a foe it can hurt, Dashing with
 *   its Bonus Action first when that step would still leave every foe out of its reach.
 * - Otherwise it hides with its Bonus Action, walks on after a Dash, escapes the first grapple holding it, Dashes
 *   with its action when it has no movement left and a foe still stands, Dodges beside a foe, or ends its turn.
 */
internal fun DndState.monsterTurn(turn: TurnOf, rulebook: Rulebook): TurnChoice {
    val actor = actors.getValue(turn.actor)
    val choices = turn.choices
    choices.firstOrNull { it is TurnChoice.StandUp }?.let { return it }
    choices.filterIsInstance<TurnChoice.Use>()
        .sortedWith(
            compareBy<TurnChoice.Use> { coverAgainst(actor, actors.getValue(it.target)) == Cover.ThreeQuarters }
                .thenBy { actors.getValue(it.target).hp }
                .thenByDescending { actor.routineOf(it.action, rulebook).size },
        )
        .firstOrNull()
        ?.let { return it }
    val move = choices.firstOrNull { it is TurnChoice.Move }
    val step = if (move != null && actor.budget.action) stepToward(actor, rulebook) else null
    if (move != null && step != null) {
        val bonusDash = choices.firstOrNull { it is TurnChoice.Dash && it.spending == TurnChoice.Spending.BonusAction }
        return if (bonusDash != null && !reachesFrom(actor, step, rulebook)) bonusDash else move
    }
    choices.firstOrNull { it is TurnChoice.Hide && it.spending == TurnChoice.Spending.BonusAction }?.let { return it }
    if (move != null && actor.took(Tactic.Dash) > 0 && stepToward(actor, rulebook) != null) return move
    choices.firstOrNull { it is TurnChoice.Escape }?.let { return it }
    val standing = combat?.order.orEmpty().map(actors::getValue).filter { it.side != actor.side && !it.isDown }
    val dash = choices.firstOrNull { it is TurnChoice.Dash && it.spending == TurnChoice.Spending.Action }
    if (dash != null && move == null && standing.isNotEmpty()) return dash
    val dodge = choices.firstOrNull { it is TurnChoice.Dodge && it.spending == TurnChoice.Spending.Action }
    if (dodge != null && standing.any { feetBetween(actor, it) <= BESIDE }) return dodge
    return TurnChoice.Pass
}

/** Where the monster [asked] where to move steps: nearer the foes it can hurt, or nowhere. */
internal fun DndState.monsterMove(asked: MoveTo, rulebook: Rulebook) =
    asked.toward(stepToward(actors.getValue(asked.actor), rulebook))

private const val BESIDE = 5
