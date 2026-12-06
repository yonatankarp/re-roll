package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.Battlemap
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight an adventure sets up: the monsters it fields, so many of each in the order listed, and the [battlemap] it is
 * fought on, if it has one; without one the two sides face each other in rows. Built only by [DndEncounter.of].
 */
class DndEncounter private constructor(
    override val id: Encounter.Id,
    fielded: List<Fielded>,
    val battlemap: Battlemap?,
) : Encounter {
    val fielded: List<Fielded> = fielded.toList()

    override val references: List<ContentId> get() = fielded.map { it.monster }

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

        /** Its map has [starts] start squares for the [monsters] it fields. */
        data class TooFewStarts(val starts: Int, val monsters: Long) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val encounter: DndEncounter) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /** The encounter, or what is wrong with it: no monster, then a map with fewer monster starts than monsters. */
        fun of(id: Encounter.Id, fielded: List<Fielded>, battlemap: Battlemap?): Result {
            val count = fielded.sumOf { it.count.toLong() }
            val starts = battlemap?.monsterStarts?.size
            val findings = buildList {
                if (fielded.isEmpty()) add(Finding.NoMonsters)
                if (starts != null && starts < count) add(Finding.TooFewStarts(starts, count))
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(DndEncounter(id, fielded, battlemap))
        }
    }
}
