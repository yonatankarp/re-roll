package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * When a monster an encounter fields gives up the fight, by fleeing or surrendering: once its own break is met, or,
 * for a [group], once any of the monsters fielded on its line meets it, when they all give up together.
 */
sealed interface Break {
    val group: Boolean

    /** Once it is Bloodied: at half its Hit Points or fewer. */
    data class Bloodied(override val group: Boolean = false) : Break

    /** Once it is at [hp] Hit Points or fewer, 1 or more, and not down. */
    data class AtHp(val hp: Int, override val group: Boolean = false) : Break {
        init {
            require(hp >= 1) { "A monster breaks at 1 Hit Point or more, not $hp" }
        }
    }

    /**
     * Once [count], 1 or more, of the creatures of each of the [monsters], one or more, fielded in the same fight are
     * down.
     */
    class Falls(monsters: List<ContentId>, val count: Int = 1, override val group: Boolean = false) : Break {
        val monsters: List<ContentId> = monsters.toList()

        init {
            require(this.monsters.isNotEmpty()) { "A monster breaks once some monster falls" }
            require(count >= 1) { "A monster breaks once 1 or more fall, not $count" }
        }

        override fun equals(other: Any?): Boolean =
            other is Falls && other.monsters == monsters && other.count == count && other.group == group

        override fun hashCode(): Int = listOf(monsters, count, group).hashCode()

        override fun toString(): String = "Falls(monsters=$monsters, count=$count, group=$group)"
    }

    /** Once [count], 1 to all of them, of the [objects] on the fight's map, one or more and each once, are destroyed. */
    class Destroyed(objects: List<MapObject.Id>, val count: Int = 1, override val group: Boolean = false) : Break {
        val objects: List<MapObject.Id> = objects.toList()

        init {
            require(this.objects.isNotEmpty()) { "A monster breaks once some object is destroyed" }
            require(this.objects.distinct().size == this.objects.size) { "A break names each object once" }
            require(count in 1..this.objects.size) { "A monster breaks once 1 to ${this.objects.size} objects are destroyed, not $count" }
        }

        override fun equals(other: Any?): Boolean =
            other is Destroyed && other.objects == objects && other.count == count && other.group == group

        override fun hashCode(): Int = listOf(objects, count, group).hashCode()

        override fun toString(): String = "Destroyed(objects=$objects, count=$count, group=$group)"
    }
}
