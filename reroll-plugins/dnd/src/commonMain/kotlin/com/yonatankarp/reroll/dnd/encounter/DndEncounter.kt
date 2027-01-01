package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/**
 * A fight an adventure sets up: the monsters it fields, so many of each in the order listed, the [battlemap] it is
 * fought on, if it has one (without one the two sides face each other in rows), the [loot] the party finds if it
 * wins, whether it is fought under the sky in daylight ([sunlight]), whether it is fought wholly [underwater], whose
 * [lair] it is fought in, if anyone's, and whether it is fought by those the story set [apart] from the party alone,
 * rather than by the rest. Built only by [DndEncounter.of].
 */
class DndEncounter private constructor(
    override val id: Encounter.Id,
    fielded: List<Fielded>,
    val battlemap: Battlemap?,
    val loot: Loot?,
    val sunlight: Boolean,
    val underwater: Boolean,
    val lair: Lair?,
    val apart: Boolean,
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

    /**
     * So many of one [monster]: 1 or more, there from the start or kept out until it [arrives]. Each
     * [flees] or [surrenders] once its break is met, and the fight is won once [endsFight] of them, 1 to all of them,
     * have fallen.
     */
    data class Fielded(
        val monster: ContentId,
        val count: Int,
        val arrives: Arrives? = null,
        val flees: Break? = null,
        val surrenders: Break? = null,
        val endsFight: Int? = null,
    ) {
        init {
            require(count >= 1) { "An encounter fields at least 1 of $monster, not $count" }
            require(endsFight == null || endsFight in 1..count) { "A fight ends once 1 to $count of $monster fall, not $endsFight" }
        }
    }

    /** Whose lair a fight is fought in. */
    sealed interface Lair {
        /** The lair of the one creature it fields whose stat block is legendary, where it fields only one. */
        data object OfItsLegend : Lair

        /** The lair of the first creature it fields of [monster]. */
        data class Of(val monster: ContentId) : Lair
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

        /** A monster breaks once more creatures of [monster] fall than it fields, or any when it fields none. */
        data class FallsBeyondFielded(val monster: ContentId) : Finding

        /** A line arrives once a creature of [monster] is Bloodied, and no other line fields it. */
        data class WatchesUnfielded(val monster: ContentId) : Finding

        /** A monster breaks once the object [thing] is destroyed, which its map, or the lack of one, does not have. */
        data class DestroyedBeyondMap(val thing: MapObject.Id) : Finding

        /** It is fought in the lair of [monster], which it does not field. */
        data class LairUnfielded(val monster: ContentId) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val encounter: DndEncounter) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /**
         * The encounter, or what is wrong with it: no monster, then each name fielded on more than one line, once, in
         * the order first fielded, then a map with fewer monster starts than monsters, then each monster a break
         * waits on more of a monster falling than it fields, each monster once, in the order written, then each monster a
         * line arrives on the Bloodying of that no other line fields, each once, in the order written, then each object
         * a break waits on the destruction of that is not on the map, each once, in the order written, then a lair of a
         * monster it does not field.
         */
        fun of(
            id: Encounter.Id,
            fielded: List<Fielded>,
            battlemap: Battlemap?,
            loot: Loot?,
            sunlight: Boolean = false,
            underwater: Boolean = false,
            lair: Lair? = null,
            apart: Boolean = false,
        ): Result {
            val count = fielded.sumOf { it.count.toLong() }
            val starts = battlemap?.monsterStarts?.size
            val onMap = battlemap?.objects.orEmpty().map { it.id }.toSet()
            val findings = buildList {
                if (fielded.isEmpty()) add(Finding.NoMonsters)
                fielded.groupBy { it.monster.name }.filterValues { it.size > 1 }.keys
                    .forEach { add(Finding.NameFieldedTwice(it)) }
                if (starts != null && starts < count) add(Finding.TooFewStarts(starts, count))
                val fieldedOf = fielded.groupBy { it.monster }.mapValues { (_, lines) -> lines.sumOf { it.count } }
                fielded.flatMap { listOfNotNull(it.flees, it.surrenders) }.filterIsInstance<Break.Falls>()
                    .flatMap { falls -> falls.monsters.filter { falls.count > (fieldedOf[it] ?: 0) } }.distinct()
                    .forEach { add(Finding.FallsBeyondFielded(it)) }
                fielded.mapNotNull { line -> (line.arrives as? Arrives.Bloodied)?.monster?.takeIf { watched -> fielded.none { it !== line && it.monster == watched } } }
                    .distinct().forEach { add(Finding.WatchesUnfielded(it)) }
                fielded.flatMap { listOfNotNull(it.flees, it.surrenders) }.filterIsInstance<Break.Destroyed>()
                    .flatMap { it.objects }.filter { it !in onMap }.distinct()
                    .forEach { add(Finding.DestroyedBeyondMap(it)) }
                if (lair is Lair.Of && fielded.none { it.monster == lair.monster }) add(Finding.LairUnfielded(lair.monster))
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(DndEncounter(id, fielded, battlemap, loot, sunlight, underwater, lair, apart))
        }
    }
}
