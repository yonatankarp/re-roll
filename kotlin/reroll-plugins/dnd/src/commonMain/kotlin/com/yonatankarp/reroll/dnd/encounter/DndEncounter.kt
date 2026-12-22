package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight an adventure sets up: the monsters it fields, so many of each in the order listed, the [battlemap] it is
 * fought on, if it has one (without one the two sides face each other in rows), the [loot] the party finds if it
 * wins, and whether it is fought under the sky in daylight ([sunlight]). Built only by [DndEncounter.of].
 */
class DndEncounter private constructor(
    override val id: Encounter.Id,
    fielded: List<Fielded>,
    val battlemap: Battlemap?,
    val loot: Loot?,
    val sunlight: Boolean,
) : Encounter {
    val fielded: List<Fielded> = fielded.toList()

    /** The monsters it fields, then the items of its loot. */
    override val references: List<ContentId> get() = fielded.map { it.monster } + loot?.items.orEmpty()

    /** What the party finds when it wins: [gold], and [items] in the order listed. */
    class Loot(val gold: Coins, items: List<ContentId>) {
        val items: List<ContentId> = items.toList()

        override fun equals(other: Any?): Boolean = other is Loot && other.gold == gold && other.items == items

        override fun hashCode(): Int = listOf(gold, items).hashCode()

        override fun toString(): String = "Loot(gold=$gold, items=$items)"
    }

    /** So many of one [monster]: 1 or more. */
    data class Fielded(val monster: ContentId, val count: Int) {
        init {
            require(count >= 1) { "An encounter fields at least 1 of $monster, not $count" }
        }
    }

    /** Something that keeps an encounter from being fought as written. */
    sealed interface Finding {
        /** It fields no monster. */
        data object NoMonsters : Finding

        /**
         * It fields monsters named [name] on more than one line, as the same monster twice or two plugins' monsters of
         * one name, so their creatures would be told apart by nothing.
         */
        data class NameFieldedTwice(val name: String) : Finding

        /** Its map has [starts] start squares for the [monsters] it fields. */
        data class TooFewStarts(val starts: Int, val monsters: Long) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val encounter: DndEncounter) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /**
         * The encounter, or what is wrong with it: no monster, then each name fielded on more than one line, once, in
         * the order first fielded, then a map with fewer monster starts than monsters.
         */
        fun of(
            id: Encounter.Id,
            fielded: List<Fielded>,
            battlemap: Battlemap?,
            loot: Loot?,
            sunlight: Boolean = false,
        ): Result {
            val count = fielded.sumOf { it.count.toLong() }
            val starts = battlemap?.monsterStarts?.size
            val findings = buildList {
                if (fielded.isEmpty()) add(Finding.NoMonsters)
                fielded.groupBy { it.monster.name }.filterValues { it.size > 1 }.keys
                    .forEach { add(Finding.NameFieldedTwice(it)) }
                if (starts != null && starts < count) add(Finding.TooFewStarts(starts, count))
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(DndEncounter(id, fielded, battlemap, loot, sunlight))
        }
    }
}
