package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.progression.Level

/** How many spell slots a caster has of each spell level, from level 1 up: at most nine levels, none negative. */
class SpellSlots private constructor(private val counts: List<Int>) {
    val isEmpty: Boolean get() = counts.isEmpty()

    /** The spell levels with a slot still left once [spent] of each level are spent, lowest first. */
    fun levelsLeft(spent: (Spell.Level) -> Int): List<Spell.Level> =
        counts.indices.map { Spell.Level.of(it + 1) }.filter { spent(it) < counts[it.value - 1] }

    /** How many slots of every level are left once [spent] of each level are spent. */
    fun countLeft(spent: (Spell.Level) -> Int): Int =
        counts.indices.sumOf { maxOf(0, counts[it] - spent(Spell.Level.of(it + 1))) }

    /** A class with Spellcasting at its own [level], and the slots the class itself gives there. */
    class Caster(val slots: SpellSlots, val level: Level)

    override fun equals(other: Any?): Boolean = other is SpellSlots && other.counts == counts

    override fun hashCode(): Int = counts.hashCode()

    override fun toString(): String = counts.toString()

    companion object {
        val None: SpellSlots = SpellSlots(emptyList())

        fun parse(counts: List<Int>): SpellSlots? =
            if (counts.size <= 9 && counts.all { it >= 0 }) SpellSlots(counts.toList()) else null

        fun of(counts: List<Int>): SpellSlots = requireNotNull(parse(counts)) { "Not spell slots: $counts" }

        /**
         * The Multiclass Spellcaster table's row for two or more [casters], their caster levels added and the sum
         * kept to 20. Null for fewer than two, or when one's slots are no row of the table: then there is no
         * multiclass table to use. Pact Magic isn't Spellcasting, so the caller leaves a class with it out.
         */
        fun multiclass(casters: List<Caster>): SpellSlots? {
            val levels = casters.map(::casterLevel)
            if (levels.size < 2 || levels.any { it == 0 }) return null
            return TABLE[minOf(TABLE.size, levels.sum()) - 1]
        }
    }
}

// The Multiclass Spellcaster table, which is also a full caster's own slot table. Row n is caster level n.
private val TABLE = listOf(
    listOf(2),
    listOf(3),
    listOf(4, 2),
    listOf(4, 3),
    listOf(4, 3, 2),
    listOf(4, 3, 3),
    listOf(4, 3, 3, 1),
    listOf(4, 3, 3, 2),
    listOf(4, 3, 3, 3, 1),
    listOf(4, 3, 3, 3, 2),
    listOf(4, 3, 3, 3, 2, 1),
    listOf(4, 3, 3, 3, 2, 1),
    listOf(4, 3, 3, 3, 2, 1, 1),
    listOf(4, 3, 3, 3, 2, 1, 1),
    listOf(4, 3, 3, 3, 2, 1, 1, 1),
    listOf(4, 3, 3, 3, 2, 1, 1, 1),
    listOf(4, 3, 3, 3, 2, 1, 1, 1, 1),
    listOf(4, 3, 3, 3, 3, 1, 1, 1, 1),
    listOf(4, 3, 3, 3, 3, 2, 1, 1, 1),
    listOf(4, 3, 3, 3, 3, 2, 2, 1, 1),
).map(SpellSlots::of)

// A caster whose slots are the table's row at its own level counts that level: a full caster. One whose slots are
// another row of the table counts half its level, rounded up, as a Paladin or Ranger. Any other slots count nothing.
private fun casterLevel(caster: SpellSlots.Caster): Int {
    if (caster.slots !in TABLE) return 0
    val level = caster.level.value
    return if (TABLE[level - 1] == caster.slots) level else (level + 1) / 2
}
