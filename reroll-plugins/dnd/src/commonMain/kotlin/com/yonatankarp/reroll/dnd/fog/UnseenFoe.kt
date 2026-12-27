package com.yonatankarp.reroll.dnd.fog

import com.yonatankarp.reroll.dnd.sight.SensesOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * Whether [id] is a foe of the party that the party does not see now, in a fight that hides what the party has not
 * seen: what the party is told leaves it out.
 */
fun DndState.unseenFoe(id: ActorId, senses: SensesOf): Boolean {
    val actor = actors[id] ?: return false
    return actor.side != Actor.Side.Party && fogged && id !in partySight(senses).foes
}
