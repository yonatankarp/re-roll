package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageTaken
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
 * the damage leave of the whole, the half, or none, kept to its Hit Points and Temporary Hit Points less 1. Damage it
 * absorbs heals nothing.
 */
internal fun DndState.sceneDamaged(damage: DndEffect.SceneDamage, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val hits = damage.hits.count(dice)
    val rolled = (1..hits).sumOf { maxOf(0, damage.dice.roll(dice, 1) + damage.bonus) }
    return caughtBy(damage.whom).flatMap { target ->
        val save = damage.save?.let { target.rollSave(it.ability, it.dc, this, rulebook, dice) }
        val taken = when {
            save?.saved != true -> rolled
            damage.save.half -> halved(rolled)
            else -> 0
        }
        val defended = when (val after = target.damageResponse(rulebook).taken(taken, damage.type)) {
            is DamageTaken.Hurt -> after.amount
            is DamageTaken.Healed -> 0
        }
        val amount = minOf(partyShare(target, defended), target.tempHp + target.hp - 1)
        val damaged = DndEvent.Damaged(target.id, amount, critical = false, massive = false, type = damage.type)
        listOfNotNull(save?.rolled, damaged.takeIf { amount > 0 }).map { Occurrence.Own(it) }
    }
}

// The player's character, or every living character of the party, in the order they joined it.
private fun DndState.caughtBy(whom: DndEffect.SceneDamage.Whom): List<Actor> = when (whom) {
    DndEffect.SceneDamage.Whom.Player -> listOfNotNull(actors[ActorId.PLAYER])
    DndEffect.SceneDamage.Whom.Party -> actors.values.filter { it.side == Actor.Side.Party && it.monster == null }
}.filterNot { it.isDead }
