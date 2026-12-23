package com.yonatankarp.reroll.dnd.view.rest

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * What a member gained from the rest [rested] ended, read against the run [before] it: "+6 HP, 1 Hit Die spent" after a
 * Short Rest, "+9 HP, 2 Hit Dice regained" after a Long Rest.
 */
internal fun gained(rested: DndEvent.Rested, before: DndState): String = when (rested.rest) {
    Rest.Short -> "+${rested.healed} HP, ${hitDice(rested.hitDiceSpent)} spent"
    Rest.Long -> {
        val spent = before.actors[rested.actor]?.spent?.get(Actor.Resource.HitDice) ?: 0
        "+${rested.healed} HP, ${hitDice(maxOf(0, spent - rested.spent[Actor.Resource.HitDice]))} regained"
    }
}

private fun hitDice(count: Int): String = "$count Hit ${if (count == 1) "Die" else "Dice"}"
