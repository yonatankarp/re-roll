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
 * there, taken off the last of it first, with what was taken off kept as the damage it held off ([DndEvent.Damaged.held]),
 * and it is neither defeated nor downed. Damage that kills a party member outright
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
    val save = after.actors.getValue(target).rollSave(Ability.Constitution, Dc.of(FORTITUDE_DC + dealt.takenBy(target)), after, rulebook, dice)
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

// The damage to [held] in [events] cut, from the last hurt back, to what leaves it at 1 Hit Point, and the damage held
// off kept on one hurt, so the damage taken is still read off the events ([takenBy]): the last that still deals some,
// or the last of all when none does, as for a creature held at the 1 Hit Point it had, told as 0. Any other hurt cut to
// nothing is not told.
private fun heldAtOne(held: Actor, events: List<Occurrence<DndEvent>>): List<Occurrence<DndEvent>> {
    val over = events.damageTo(held.id) - (held.tempHp + held.hp - 1)
    var left = over
    val cut = events.asReversed().map { occurrence ->
        val hurt = occurrence.hurtTo(held.id)
        if (hurt == null || left <= 0) return@map occurrence
        val taken = minOf(left, hurt.amount)
        left -= taken
        Occurrence.Own(hurt.copy(amount = hurt.amount - taken, deathSaves = null))
    }.asReversed()
    val hurts = cut.indices.filter { cut[it].hurtTo(held.id) != null }
    val keeper = hurts.lastOrNull { (cut[it].hurtTo(held.id)?.amount ?: 0) > 0 } ?: hurts.last()
    return cut.mapIndexedNotNull { at, occurrence ->
        val hurt = occurrence.hurtTo(held.id)
        when {
            hurt == null -> occurrence
            at == keeper -> Occurrence.Own(hurt.copy(held = over))
            hurt.amount == 0 -> null
            else -> occurrence
        }
    }
}

// The damage this occurrence deals [actor], if it is one.
private fun Occurrence<DndEvent>.hurtTo(actor: ActorId): DndEvent.Damaged? =
    ((this as? Occurrence.Own)?.event as? DndEvent.Damaged)?.takeIf { it.actor == actor }
