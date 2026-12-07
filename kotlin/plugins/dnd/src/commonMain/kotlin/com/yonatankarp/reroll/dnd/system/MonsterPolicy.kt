package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.state.DndState

// How the rules play a monster's turn: simple, predictable rules, so a fight stays as hard as it is written.

/**
 * What the monster whose [turn] it is does with it:
 * - Prone, it stands up first.
 * - It attacks when it can: the foe not behind three-quarters cover before one that is, then the one with the fewest
 *   Hit Points, then with the attack whose Multiattack makes the most attacks, the first offered among equals.
 * - With nothing to attack and its action left, it moves when a step brings it nearer a foe it can hurt.
 * - Otherwise it finishes its turn as the rules finish any (see [finishedTurn]).
 */
internal fun DndState.monsterTurn(turn: TurnOf, rulebook: Rulebook): TurnChoice {
    val actor = actors.getValue(turn.actor)
    val choices = turn.choices
    choices.firstOrNull { it is TurnChoice.StandUp }?.let { return it }
    val attack = choices.filterIsInstance<TurnChoice.Use>()
        .sortedWith(
            compareBy<TurnChoice.Use> { coverAgainst(actor, actors.getValue(it.target)) == Cover.ThreeQuarters }
                .thenBy { actors.getValue(it.target).hp }
                .thenByDescending { actor.routineOf(it.action, rulebook).size },
        )
        .firstOrNull()
    val move = choices.firstOrNull { it is TurnChoice.Move }
    val moving = move?.takeIf { actor.budget.action && stepToward(actor, rulebook) != null }
    return finishedTurn(actor, choices, attack ?: moving ?: TurnChoice.Pass, rulebook)
}

/** Where the monster [asked] where to move steps: nearer the foes it can hurt, or nowhere. */
internal fun DndState.monsterMove(asked: MoveTo, rulebook: Rulebook) =
    asked.toward(stepToward(actors.getValue(asked.actor), rulebook))
