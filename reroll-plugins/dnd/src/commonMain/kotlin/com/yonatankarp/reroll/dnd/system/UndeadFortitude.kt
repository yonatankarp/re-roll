package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * Undead Fortitude, on the [dealt] events of one instance of damage to [target], dealt on [this] state: where they drop a
 * stat block that prints it from 1 or more Hit Points to 0, none of the damage Radiant and none of it a [critical] hit's,
 * it makes a Constitution saving throw with a DC of 5 plus the damage taken, rolled after the damage. On a failure the
 * save is told before it is defeated; on a success it drops to 1 Hit Point instead: the damage told is what leaves it
 * there, taken off the last of it first, and it is neither defeated nor downed. Damage that kills a party member outright
 * gives no save.
 */
internal fun DndState.fortified(
    target: ActorId,
    dealt: List<Occurrence<DndEvent>>,
    critical: Boolean,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val before = actors.getValue(target)
    if (critical || before.hp == 0 || before.build != null || !before.statBlock(rulebook).undeadFortitude) return dealt
    val hurts = dealt.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.takeIf { hurt -> hurt.actor == target } }
    val after = afterOwn(dealt)
    val dropped = after.actors[target]?.hp == 0
    if (!dropped || hurts.any { it.type == DamageType.Radiant || it.massive }) return dealt
    val save = after.actors.getValue(target).rollSave(Ability.Constitution, Dc.of(FORTITUDE_DC + hurts.sumOf { it.amount }), after, rulebook, dice)
    val told = save.events.map { Occurrence.Own(it) }
    val (dropping, rest) = dealt.partition { it.drops(target) }
    if (!save.saved) return rest + told + dropping
    return heldAtOne(before, rest) + told
}

private const val FORTITUDE_DC = 5

// What tells that the creature dropped: its defeat or downing, and the mark of the turn it dropped on.
private fun Occurrence<DndEvent>.drops(target: ActorId): Boolean = when (this) {
    is Occurrence.Told -> (event as? NarrativeEvent.ActorDefeated)?.actor == target || (event as? NarrativeEvent.ActorDowned)?.actor == target
    is Occurrence.Own -> (event as? DndEvent.OncePerTurnUsed)?.mark == Actor.TurnMark.MARK_DROPPED
}

// The damage to [held] in [events] cut, from the last hurt back, to what leaves it at 1 Hit Point; a hurt cut to nothing
// is not told.
private fun heldAtOne(held: Actor, events: List<Occurrence<DndEvent>>): List<Occurrence<DndEvent>> {
    var over = events.damageTo(held.id) - (held.tempHp + held.hp - 1)
    return events.asReversed().mapNotNull { occurrence ->
        val hurt = ((occurrence as? Occurrence.Own)?.event as? DndEvent.Damaged)?.takeIf { it.actor == held.id }
        if (hurt == null || over <= 0) return@mapNotNull occurrence
        val cut = minOf(over, hurt.amount)
        over -= cut
        if (cut == hurt.amount) null else Occurrence.Own(hurt.copy(amount = hurt.amount - cut, deathSaves = null))
    }.asReversed()
}
