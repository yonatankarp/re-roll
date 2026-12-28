package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.damage.halved
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// A trap's or a hazard's damage outside a fight. Dying outside a fight is not played, so it leaves at least 1 Hit
// Point, as a member downed in a fight gets up after it.

/**
 * [damage] dealt: its hits rolled first, then the dice of each hit with its bonus, each at least 0, once for all it
 * catches. Each one caught, in turn, makes the save, if there is one, and takes what its defences and its share of
 * the damage leave of the whole, the half, or none, kept to its Hit Points and Temporary Hit Points less 1, and then
 * the fits of laughter that sets off. Damage it absorbs heals nothing.
 */
internal fun DndState.sceneDamaged(damage: DndEffect.SceneDamage, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val hits = damage.hits.count(dice)
    val rolled = (1..hits).sumOf { maxOf(0, damage.dice.roll(dice, 1) + damage.bonus) }
    return caughtBy(damage.whom).flatMap { target ->
        val save = damage.save?.let { target.rollSave(it.ability, it.dc, this, rulebook, dice) }
        val evaded = damage.save?.let { target.evaded(it.ability, it.half, save?.saved == true, rolled) }
        val taken = when {
            evaded != null -> evaded
            save?.saved != true -> rolled
            damage.save.half -> halved(rolled)
            else -> 0
        }
        val damaged = sceneHurt(target, taken, damage.type, rulebook)
        (save?.events.orEmpty() + listOfNotNull(damaged)).map { Occurrence.Own(it) } +
            damaged?.let { afterOwn(listOf(Occurrence.Own(it))).laughedOutOfAFight(target.id, damage.type, rulebook, dice) }.orEmpty()
    }
}

// What [taken] of [type] does to [target]: what its defences and its share leave of it, kept to its Hit Points and
// Temporary Hit Points less 1; none when that is nothing.
private fun DndState.sceneHurt(target: Actor, taken: Int, type: DamageType, rulebook: Rulebook): DndEvent.Damaged? {
    val defended = when (val after = target.damageResponse(rulebook).taken(taken, type)) {
        is DamageTaken.Hurt -> after.amount
        is DamageTaken.Healed -> 0
    }
    val amount = minOf(partyShare(target, defended), target.tempHp + target.hp - 1)
    return DndEvent.Damaged(target.id, amount, critical = false, massive = false, type = type).takeIf { amount > 0 }
}

// [target]'s fits of laughter at damage of [type] outside a fight: each its save, and on a failure the laughter's
// damage, as a trap's is kept; the minute it is Incapacitated passes with the scene.
private fun DndState.laughedOutOfAFight(target: ActorId, type: DamageType, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val events = mutableListOf<Occurrence<DndEvent>>()
    actors.getValue(target).laughters(setOf(type), rulebook).forEach { (_, laughter) ->
        val now = afterOwn(events)
        val laughing = now.actors.getValue(target)
        val save = laughing.rollSave(laughter.save.ability, laughter.save.dc, now, rulebook, dice)
        val hurt = if (save.saved) null else afterOwn(events).sceneHurt(laughing, laughter.damage.roll(dice, 1), laughter.type, rulebook)
        events += (save.events + listOfNotNull(hurt)).map { Occurrence.Own(it) }
    }
    return events
}

// The living player's character, set apart or not, as it still plays the scene; or every living character of the party,
// in the order they joined it, but one [away] from it.
private fun DndState.caughtBy(whom: DndEffect.SceneDamage.Whom): List<Actor> = when (whom) {
    DndEffect.SceneDamage.Whom.Player -> listOfNotNull(actors[ActorId.PLAYER]).filterNot { it.isDead }
    DndEffect.SceneDamage.Whom.Party ->
        actors.values.filter { it.side == Actor.Side.Party && it.monster == null && !it.isDead && it.id !in away }
}
