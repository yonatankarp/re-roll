package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * Each living party member's charged items regaining charges as dawn comes: member by member, item by item and copy by
 * copy in the order it carries them, each copy that has spent some rolling what its item regains, kept to those spent.
 */
// shortcut: dawn comes as a Long Rest ends, once a day as a Long Rest may be taken; upgrade when the hours of the day
// are kept.
internal fun DndState.chargesRegainedAtDawn(rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> =
    actors.values.filter { it.side == Actor.Side.Party && !it.isDead }.flatMap { member ->
        member.chargesSpent.flatMap { (item, spent) ->
            val regained = rulebook.item(item)?.charges?.regained ?: return@flatMap emptyList()
            spent.withIndex().filter { it.value > 0 }.mapNotNull { (copy, charges) ->
                val count = minOf(charges, regained.roll(member.numbers(rulebook), dice, 1))
                if (count >= 1) Occurrence.Own(DndEvent.ChargesRegained(member.id, item, copy, count)) else null
            }
        }
    }
