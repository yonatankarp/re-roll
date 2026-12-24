package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.state.DndState

// How the rules play a monster's turn: simple, predictable rules, so a fight stays as hard as it is written.

/**
 * What the monster whose [turn] it is does with it:
 * - Prone, it stands up first.
 * - It attacks when it can: the foe not behind three-quarters cover before one that is, then the one with the fewest
 *   Hit Points, then with the attack whose Multiattack makes the most attacks, the first offered among equals. A save its
 *   stat block forces counts as one attack, but one of limited use that reaches a foe comes before any attack, its foe
 *   picked as an attack's is, as a monster uses such an ability as quickly and as often as it can (SRD 5.2.1, Running a
 *   Monster).
 * - With nothing to attack and its action left, it moves when a step brings it nearer a foe it can hurt.
 * - Otherwise it finishes its turn as the rules finish any (see [finishedTurn]).
 */
internal fun DndState.monsterTurn(turn: TurnOf, rulebook: Rulebook): TurnChoice {
    val actor = actors.getValue(turn.actor)
    val choices = turn.choices
    choices.firstOrNull { it.kind == ChoiceKind.StandUp }?.let { return it }
    val uses = choices.mapNotNull { it.attack }
    // shortcut: an attack of limited use still ranks by its routine, below a Multiattack, though the same SRD rule puts it
    // first. Upgrade with a policy slice that measures the change.
    val limitedSaves = uses.filter { actor.saveActionOf(it.action, rulebook)?.uses != null }
    val attack = limitedSaves.ifEmpty { uses }
        .sortedWith(
            compareBy<TurnChoice.Use> { coverAgainst(actor, actors.getValue(it.target)) == Cover.ThreeQuarters }
                .thenBy { actors.getValue(it.target).hp }
                .thenByDescending { if (actor.saveActionOf(it.action, rulebook) != null) 1 else actor.routineOf(it.action, rulebook).size },
        )
        .firstOrNull()
    val move = choices.firstOrNull { it.kind == ChoiceKind.Move }
    val moving = move?.takeIf { actor.budget.action && stepToward(actor, rulebook) != null }
    return finishedTurn(actor, choices, attack ?: moving ?: TurnChoice.Pass, rulebook)
}

/** Where the monster [asked] where to move steps: nearer the foes it can hurt, or nowhere. */
internal fun DndState.monsterMove(asked: MoveTo, rulebook: Rulebook) =
    asked.toward(stepToward(actors.getValue(asked.actor), rulebook))

/** This choice when it is an attack with one of the creature's actions; null for any other. */
private val TurnChoice.attack: TurnChoice.Use?
    get() = when (this) {
        is TurnChoice.Use -> this
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
        is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Smash,
        is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand, is TurnChoice.Flee,
        is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Cast,
        is TurnChoice.Read,
        -> null
    }
