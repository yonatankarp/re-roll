package com.yonatankarp.reroll.dnd.encounter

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
}
