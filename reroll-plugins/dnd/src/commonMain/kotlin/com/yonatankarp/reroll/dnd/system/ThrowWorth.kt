package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.Judge.Companion.AN_ITEM

/**
 * What throwing [use] is worth: the damage its target likely takes, failing its save against the throw's DC and taking
 * none on a success, less the price of an item used up.
 */
internal fun Judge.throwWorth(actor: Actor, use: TurnChoice.UseItem): Double {
    val thrown = checkNotNull(rulebook.item(use.item)?.thrown) { "${use.item} is not thrown" }
    val target = state.actors.getValue(use.aim.target)
    val saved = target.saveChance(thrown.save, thrown.dcOf(actor, rulebook).value, rulebook)
    val dealt = target.damageResponse(rulebook).takenOnAverage(thrown.damage.amount.doubledAverage(actor.numbers(rulebook)) / 2.0, thrown.damage.type)
    val gained = hurtWorth(target, (1 - saved) * dealt)
    if (gained <= 0) return gained
    return gained - AN_ITEM * reference(actor)
}
