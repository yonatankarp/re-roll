package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * One of the player's living companions, the characters of the party but the player's, picked by one roll among them
 * in the party's order, thinks [by] better of the player's choice; none does, and no die is rolled, when none lives.
 */
internal fun DndState.approvalMoved(by: Int, dice: Dice): List<Occurrence<DndEvent>> {
    val living = actors.values.filter { it.side == Actor.Side.Party && it.id != ActorId.PLAYER && it.monster == null && !it.isDead }
    if (living.isEmpty()) return emptyList()
    return listOf(Occurrence.Own(DndEvent.Approved(living[dice.roll(living.size) - 1].id, by)))
}
