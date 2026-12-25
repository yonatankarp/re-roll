package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// What a stat block's spell attack goes off in as its shard explodes, hit or miss.

/**
 * Each living creature [burst] round [target] catches, in the Initiative order, with the cover it has against it: the
 * target, which has none, and each other creature within the burst's radius of the target's square, the attacker and
 * its allies as well as its foes, as printed, with the cover it has from that square; none behind Total Cover from it.
 * None where the target stands nowhere.
 */
internal fun DndState.caughtRound(target: Actor, burst: Monster.Action.Burst): List<Pair<Actor, Cover>> {
    val centre = squareOf(target) ?: return emptyList()
    return everyoneIn().mapNotNull { creature ->
        val at = checkNotNull(squareOf(creature)) { "${creature.id.value} stands nowhere" }
        val cover = if (creature.id == target.id) Cover.None else coverBetween(centre, at, setOf(target.id, creature.id))
        (creature to cover).takeIf { centre.feetTo(at) <= burst.radius && cover != Cover.Total }
    }
}
