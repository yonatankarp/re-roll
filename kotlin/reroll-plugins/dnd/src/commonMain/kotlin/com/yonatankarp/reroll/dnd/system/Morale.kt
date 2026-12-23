package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.LeftFight.Way
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A monster giving up the fight its encounter says it gives up: fleeing or surrendering once its break is met.

/**
 * The way [actor] gives up the fight now, its encounter's break met: surrendering before fleeing, and surrendering when
 * it would flee but cannot get away; null while it fights on, is down or has no break. A break for its whole line is
 * met once any of the monsters of its stat block in the fight meets it, one down among them.
 */
internal fun DndState.givingUp(actor: Actor, rulebook: Rulebook): Way? {
    val breaks = combat?.plan?.breaks?.get(actor.id) ?: return null
    return when {
        actor.isDown -> null
        meets(actor, breaks.surrenders, rulebook) -> Way.Surrendered
        // shortcut: one that cannot get away gives up as surrendering (weaker than trying to), until fleeing is moved.
        meets(actor, breaks.flees, rulebook) -> if (actor.canGetAway(rulebook)) Way.Fled else Way.Surrendered
        else -> null
    }
}

private fun DndState.meets(actor: Actor, at: Break?, rulebook: Rulebook): Boolean {
    if (at == null) return false
    val line = if (at.group) actors.values.filter { it.side == actor.side && it.monster == actor.monster } else listOf(actor)
    return line.any { met(it, at, rulebook) }
}

private fun DndState.met(actor: Actor, at: Break, rulebook: Rulebook): Boolean = when (at) {
    is Break.Bloodied -> actor.hp * 2 <= actor.maxHp(rulebook)
    is Break.AtHp -> actor.hp <= at.hp
    is Break.Falls -> at.monsters.all { monster -> actors.values.count { it.monster?.content == monster && it.isDown } >= at.count }
    is Break.Destroyed -> combat?.objects.orEmpty().count { it.of.id in at.objects && it.destroyed } >= at.count
}

// A creature gets away on its own feet: not held in place, not Incapacitated, and with some speed to walk.
private fun Actor.canGetAway(rulebook: Rulebook): Boolean =
    !isHeldInPlace && !isIncapacitated && walkSpeed(rulebook) > 0

/**
 * [actor] leaving the fight the [way] it gives up: its concentration ends, then what it laid on anyone else, each
 * source once, then it is gone.
 */
internal fun DndState.leaving(actor: Actor, way: Way): List<Occurrence<DndEvent>> {
    val stopped = listOfNotNull(actor.concentratingOn?.let { DndEvent.ConcentrationEnded(actor.id) })
    val after = stopped.fold(this) { state, event -> state.apply(event) }
    val laid = after.actors.values.filter { it.id != actor.id }.flatMap { other ->
        other.effects.filter { it.caster == actor.id }.map { it.source }.distinct()
            .map { DndEvent.EffectEnded(other.id, it, actor.id) }
    }
    return (stopped + laid + DndEvent.LeftFight(actor.id, way)).map { Occurrence.Own(it) }
}

/**
 * As a turn ends, before anything else of it, each monster but the one whose turn it is that gives up: those
 * surrendering go at once, in the order, then the first to flee, after the Opportunity Attacks of the foes it is in the
 * reach of, as when the party runs; the turn's end then looks at the fight and goes on, so the next to flee goes after.
 * One whose turn it is gives up as the next turn ends, before its own comes round again. Null when none gives up.
 */
internal fun DndState.givingUpAsTheTurnEnds(combat: Combat, rulebook: Rulebook): Stepped? {
    val giving = combat.order.filter { it != combat.current }.mapNotNull(actors::get)
        .mapNotNull { actor -> givingUp(actor, rulebook)?.let { actor to it } }
    if (giving.isEmpty()) return null
    var after = this
    val surrendered = giving.filter { it.second == Way.Surrendered }.flatMap { (actor, _) ->
        after.leaving(after.actors.getValue(actor.id), Way.Surrendered).also { after = after.afterOwn(it) }
    }
    val looked = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.EndTurn))
    val runner = giving.firstOrNull { it.second == Way.Fled }?.first ?: return SystemResult(surrendered, looked)
    val attacks = after.provokedByFleeing(after.actors.getValue(runner.id), rulebook)
    return SystemResult(
        events = surrendered + attacks.map { reactionSpent(it) },
        next = attacks.map { Next.Run(after.rollOf(it, runner.id)) } +
            Next.Run(DndFrame.Escape(runner.id)) + looked,
    )
}

/**
 * The Reactions of the monsters that give up as the fight is looked at, still to be spent: one that gives up makes
 * none before it leaves.
 */
internal fun DndState.reactionsGivenUp(rulebook: Rulebook): List<DndEvent> = combat?.order.orEmpty().mapNotNull(actors::get)
    .filter { it.budget.reaction && givingUp(it, rulebook) != null }
    .map { DndEvent.BudgetSpent(it.id, Actor.Budget.Part.Reaction) }
