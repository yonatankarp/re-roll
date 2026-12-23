package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What the encounter a fight is set out from says of how it goes on, kept with the fight: the monsters still to
 * [arrivals], in the order fielded, when each monster gives up ([breaks]), and the [endings] that win it early.
 */
class FightPlan(arrivals: List<Arrival>, breaks: Map<ActorId, Breaks>, endings: List<Ending>) {
    val arrivals: List<Arrival> = arrivals.toList()

    val breaks: Map<ActorId, Breaks> = breaks.toMap()

    val endings: List<Ending> = endings.toList()

    init {
        require(this.arrivals.map { it.actor }.distinct().size == this.arrivals.size) { "A monster arrives once" }
    }

    /**
     * The monster [actor], of the stat block [monster], arriving on [at] as [round], 2 or later, begins; with no square
     * where the map had no room left for it as the fight began.
     */
    data class Arrival(val round: Int, val actor: ActorId, val monster: Monster.Id, val at: Square?) {
        init {
            require(round >= 2) { "A monster arrives in round 2 or later, not $round" }
        }
    }

    /** When a monster flees ([flees]) and when it surrenders ([surrenders]): one of them at least. */
    data class Breaks(val flees: Break?, val surrenders: Break?) {
        init {
            require(flees != null || surrenders != null) { "A monster that never gives up has no breaks" }
        }
    }

    /** The fight is won once [falls] of the [actors], 1 to all of them, have fallen. */
    class Ending(actors: List<ActorId>, val falls: Int) {
        val actors: List<ActorId> = actors.toList()

        init {
            require(falls in 1..this.actors.size) { "A fight ends once 1 to ${this.actors.size} fall, not $falls" }
        }

        override fun equals(other: Any?): Boolean = other is Ending && other.actors == actors && other.falls == falls

        override fun hashCode(): Int = listOf(actors, falls).hashCode()

        override fun toString(): String = "Ending(actors=$actors, falls=$falls)"
    }

    /** Whether it holds nothing: a fight that goes as every fight does. */
    val isEmpty: Boolean get() = arrivals.isEmpty() && breaks.isEmpty() && endings.isEmpty()

    override fun equals(other: Any?): Boolean =
        other is FightPlan && other.arrivals == arrivals && other.breaks == breaks && other.endings == endings

    override fun hashCode(): Int = listOf(arrivals, breaks, endings).hashCode()

    override fun toString(): String = "FightPlan(arrivals=$arrivals, breaks=$breaks, endings=$endings)"

    companion object {
        /** No arrivals, no breaks and no early ends. */
        val NONE = FightPlan(emptyList(), emptyMap(), emptyList())
    }
}
