package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// How the rules play a monster's turn: simple, predictable rules, so a fight stays as hard as it is written.

/**
 * What the monster whose [turn] it is does with it:
 * - Prone, it stands up first.
 * - It heals the Bloodied creature of its side with the fewest Hit Points where a sure action of its reaches one, then
 *   pulls in a foe its action holds where a sure action of its can.
 * - It shifts into another shape of its own with the Bonus Action where that shape is likely to deal more damage this
 *   round ([shapeGain]), the one dealing most first.
 * - A condition a sure action of its gives with the Bonus Action (Invisibility) it gives before it attacks or moves in;
 *   one that takes its action, only where nothing of its reaches a foe to attack this turn. Each goes to itself first,
 *   then to another of its side, never to one that has the condition already, nor while it holds Concentration.
 * - It attacks when it can: the foe not behind three-quarters cover before one that is, then the one with the fewest
 *   Hit Points, then with the attack whose Multiattack makes the most attacks, the first offered among equals. A save its
 *   stat block forces, or a sure action's damage, counts as one attack, but one of limited use that reaches a foe comes before any attack, its foe
 *   picked as an attack's is, as a monster uses such an ability as quickly and as often as it can (SRD 5.2.1, Running a
 *   Monster).
 * - With nothing to attack and its action left, it moves when a step brings it nearer a foe it can hurt.
 * - Otherwise it finishes its turn as the rules finish any (see [finishedTurn]).
 */
internal fun DndState.monsterTurn(turn: TurnOf, rulebook: Rulebook): TurnChoice {
    val actor = actors.getValue(turn.actor)
    val choices = turn.choices
    choices.firstOrNull { it.kind == ChoiceKind.StandUp }?.let { return it }
    val (helps, uses) = choices.mapNotNull { it.attack }.partition { actor.sureActionOf(it.action, rulebook)?.helps == true }
    val heal = helps.filter { actor.sureActionOf(it.action, rulebook)?.does is Monster.SureAction.Does.Heal }
        .filter { actors.getValue(it.target).isBloodied(rulebook) }
        .minByOrNull { actors.getValue(it.target).hp }
    val pull = helps.firstOrNull { actor.sureActionOf(it.action, rulebook)?.does is Monster.SureAction.Does.Pull }
    // A condition goes to the monster itself first, then the others in the Initiative order, to one that has it from
    // nothing yet and only while the monster holds no Concentration it would end.
    val (bonusGive, actionGive) = helps
        .filter { choice -> actor.gives(choice, rulebook)?.let { !actors.getValue(choice.target).has(it.condition) } == true && actor.concentratingOn == null }
        .sortedBy { it.target != actor.id }
        .partition { actor.sureActionOf(it.action, rulebook)?.bonusAction == true }
    // shortcut: a Shape-Shift that takes the action is never taken, only one with the Bonus Action (weaker); upgrade when
    // the policy weighs a turn spent shifting against the attacks it gives up.
    val shift = helps.mapNotNull { choice -> actor.shiftOf(choice, rulebook)?.let { choice to shapeGain(actor, it.first, it.second, rulebook) } }
        .filter { (_, gain) -> gain > 0 }
        .maxByOrNull { (_, gain) -> gain }?.first
    // shortcut: an attack of limited use still ranks by its routine, below a Multiattack, though the same SRD rule puts it
    // first. Upgrade with a policy slice that measures the change.
    val limitedSaves = uses.filter { (actor.saveActionOf(it.action, rulebook)?.uses ?: actor.sureActionOf(it.action, rulebook)?.uses) != null }
    val attack = limitedSaves.ifEmpty { uses }
        .sortedWith(
            compareBy<TurnChoice.Use> { coverAgainst(actor, actors.getValue(it.target)) == Cover.ThreeQuarters }
                .thenBy { actors.getValue(it.target).hp }
                .thenByDescending { if (actor.routinesOnce(it.action, rulebook)) 1 else actor.routineOf(it.action, rulebook).size },
        )
        .firstOrNull()
    val move = choices.firstOrNull { it.kind == ChoiceKind.Move }
    val moving = move?.takeIf { actor.budget.action && stepToward(actor, rulebook) != null }
    return finishedTurn(actor, choices, heal ?: pull ?: shift ?: bonusGive.firstOrNull() ?: attack ?: actionGive.firstOrNull() ?: moving ?: TurnChoice.Pass, rulebook)
}

/** Where the monster [asked] where to move steps: nearer the foes it can hurt, or nowhere. */
internal fun DndState.monsterMove(asked: MoveTo, rulebook: Rulebook) =
    asked.toward(stepToward(actors.getValue(asked.actor), rulebook))

/** Whether [this] monster's [action] is a save or a sure action, which makes its one go as one attack. */
private fun Actor.routinesOnce(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    saveActionOf(action, rulebook) != null || sureActionOf(action, rulebook) != null

/** Whether [this] sure action helps rather than harms: a heal, a pull, a condition given or a shift, never its damage. */
private val Monster.SureAction.helps: Boolean
    get() = when (does) {
        is Monster.SureAction.Does.Heal, is Monster.SureAction.Does.Pull, is Monster.SureAction.Does.Gives, is Monster.SureAction.Does.ShapeShift -> true
        is Monster.SureAction.Does.Deals -> false
    }

/** The place and the shape of [this] monster's Shape-Shift [choice] with the Bonus Action; null for any other. */
private fun Actor.shiftOf(choice: TurnChoice.Use, rulebook: Rulebook): Pair<Int, String>? {
    val place = (choice.action as? KnownAction.Id.Printed)?.index ?: return null
    val action = sureActionOf(choice.action, rulebook)?.takeIf { it.bonusAction } ?: return null
    return (action.does as? Monster.SureAction.Does.ShapeShift)?.let { place to it.shape }
}

/** The condition [this] monster's sure action [choice] gives; null where it gives none. */
private fun Actor.gives(choice: TurnChoice.Use, rulebook: Rulebook): Monster.SureAction.Does.Gives? =
    sureActionOf(choice.action, rulebook)?.does as? Monster.SureAction.Does.Gives

/** This choice when it is an attack with one of the creature's actions; null for any other. */
private val TurnChoice.attack: TurnChoice.Use?
    get() = when (this) {
        is TurnChoice.Use -> this
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
        is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack,
        is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash,
        is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand, is TurnChoice.Flee,
        is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Cast,
        is TurnChoice.Read, is TurnChoice.UseItem,
        -> null
    }
