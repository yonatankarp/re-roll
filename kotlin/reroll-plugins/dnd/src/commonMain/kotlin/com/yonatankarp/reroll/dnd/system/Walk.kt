package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.kernel.actor.ActorId

/** A move a creature can make this turn: the square it ends on, at what cost and by which way, and whom it drags along. */
class Walk(val reach: Terrain.Reach, dragged: List<Dragged>) {
    /** The creatures it grapples that come along, each to its own square, in the order they were placed. */
    val dragged: List<Dragged> = dragged.toList()

    init {
        require(reach.path.lastOrNull() == reach.square) { "A walk's way ends on its square ${reach.square}, not ${reach.path}" }
    }

    /** The squares of this walk set out on from [start], in order: [start], those walked through, and its end. */
    fun pathFrom(start: Square): List<Square> = listOf(start) + reach.path

    /** A creature dragged along on a walk, and the square it ends up on. */
    data class Dragged(val actor: ActorId, val to: Square)

    override fun equals(other: Any?): Boolean = other is Walk && other.reach == reach && other.dragged == dragged

    override fun hashCode(): Int = listOf(reach, dragged).hashCode()

    override fun toString(): String = "Walk(reach=$reach, dragged=$dragged)"
}
