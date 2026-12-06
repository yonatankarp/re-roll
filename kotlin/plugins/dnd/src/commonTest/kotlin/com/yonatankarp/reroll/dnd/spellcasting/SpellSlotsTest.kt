package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d7.ts (multiclassSlots over the Cleric's and the
// Paladin's slots from plugins/rules/srd52/classes, and rows that are not on the table).
class SpellSlotsTest {
    private class Row(val label: String, val casters: List<Pair<List<Int>, Int>>, val expected: List<Int>?)

    @Test
    fun twoOrMoreCastersAddTheirCasterLevelsOnTheMulticlassTable() {
        // Given
        val full = FULL.map { it.toList() }
        val half = HALF.map { it.toList() }
        fun cleric(level: Int) = full[level - 1] to level
        fun paladin(level: Int) = half[level - 1] to level
        val paladinWithCleric1 = listOf(
            listOf(3), listOf(3), listOf(4, 2), listOf(4, 2), listOf(4, 3), listOf(4, 3), listOf(4, 3, 2),
            listOf(4, 3, 2), listOf(4, 3, 3), listOf(4, 3, 3), listOf(4, 3, 3, 1), listOf(4, 3, 3, 1),
            listOf(4, 3, 3, 2), listOf(4, 3, 3, 2), listOf(4, 3, 3, 3, 1), listOf(4, 3, 3, 3, 1),
            listOf(4, 3, 3, 3, 2), listOf(4, 3, 3, 3, 2), listOf(4, 3, 3, 3, 2, 1), listOf(4, 3, 3, 3, 2, 1),
        )
        val top = full.last()
        val table = listOf(
            Row("none", emptyList(), null),
            Row("cleric 5 alone", listOf(cleric(5)), null),
            Row("paladin 3 alone", listOf(paladin(3)), null),
            Row("wizard 2 + cleric 1", listOf(cleric(2), cleric(1)), listOf(4, 2)),
            Row("cleric 1 + wizard 1", listOf(cleric(1), cleric(1)), listOf(3)),
        ) + (1..20).map { Row("cleric 1 + paladin $it", listOf(cleric(1), paladin(it)), paladinWithCleric1[it - 1]) } +
            (1..19).map { Row("wizard $it + cleric ${20 - it}", listOf(cleric(it), cleric(20 - it)), top) } + listOf(
                Row("paladin 3 + ranger 3", listOf(paladin(3), paladin(3)), listOf(4, 3)),
                Row("paladin 1 + ranger 1", listOf(paladin(1), paladin(1)), listOf(3)),
                Row("paladin 2 + ranger 2", listOf(paladin(2), paladin(2)), listOf(3)),
                Row("wizard 10 + paladin 10", listOf(cleric(10), paladin(10)), listOf(4, 3, 3, 3, 2, 1, 1, 1)),
                Row("cleric 12 + paladin 9", listOf(cleric(12), paladin(9)), listOf(4, 3, 3, 3, 2, 1, 1, 1, 1)),
                Row("cleric 14 + paladin 11: 20 exactly", listOf(cleric(14), paladin(11)), top),
                Row("cleric 15 + paladin 11: past the table", listOf(cleric(15), paladin(11)), top),
                Row("cleric 20 + wizard 20: past the table", listOf(cleric(20), cleric(20)), top),
                Row("slots not on the table first", listOf(listOf(1) to 1, cleric(1)), null),
                Row("slots not on the table last", listOf(cleric(1), listOf(0, 2) to 3), null),
                Row("three casters", listOf(cleric(2), cleric(2), paladin(2)), listOf(4, 3, 2)),
                Row("a level 3 caster with level 2's slots: half", listOf(listOf(3) to 3, cleric(1)), listOf(4, 2)),
                Row("a level 2 caster with level 3's slots: half", listOf(listOf(4, 2) to 2, cleric(1)), listOf(3)),
            )
        val expected = table.map { it.label to it.expected?.let(SpellSlots::of) }

        // When
        val actual = table.map { row ->
            val casters = row.casters.map { (slots, level) -> SpellSlots.Caster(SpellSlots.of(slots), Level.of(level)) }
            row.label to SpellSlots.multiclass(casters)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun slotsAreAtMostNineLevelsAndNeverNegative() {
        // Given
        val table = listOf(
            emptyList<Int>() to true,
            listOf(0) to true,
            listOf(4, 3, 3, 3, 3, 2, 2, 1, 1) to true,
            listOf(4, 3, 3, 3, 3, 2, 2, 1, 1, 1) to false,
            listOf(-1, 3) to false,
            listOf(4, -1, 3) to false,
            listOf(4, 3, -1) to false,
        )
        val expected = table.map { (counts, read) -> counts to read }

        // When
        val actual = table.map { (counts, _) -> counts to (SpellSlots.parse(counts) != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun askingOutrightForSlotsThatCannotBeFails() {
        // Given
        val expected = "Not spell slots: [2, -1]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { SpellSlots.of(listOf(2, -1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun noSlotsIsEmptyAndAnySlotsAreNot() {
        // Given
        val table = listOf(
            SpellSlots.None to true,
            SpellSlots.of(emptyList()) to true,
            SpellSlots.of(listOf(0)) to false,
            SpellSlots.of(listOf(2)) to false,
        )
        val expected = table.map { (slots, empty) -> slots to empty }

        // When
        val actual = table.map { (slots, _) -> slots to slots.isEmpty }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun slotsAreKeptAsTheyWereGivenAndEqualWhenTheirCountsAre() {
        // Given
        val counts = mutableListOf(4, 2)
        val expected = SpellSlots.of(listOf(4, 2))

        // When
        val actual = SpellSlots.of(counts)
        counts += 1

        // Then
        assertEquals(expected, actual)
        assertEquals(expected.hashCode(), actual.hashCode())
        assertEquals(expected.toString(), actual.toString())
    }

    private companion object {
        val FULL = listOf(
            intArrayOf(2), intArrayOf(3), intArrayOf(4, 2), intArrayOf(4, 3), intArrayOf(4, 3, 2), intArrayOf(4, 3, 3),
            intArrayOf(4, 3, 3, 1), intArrayOf(4, 3, 3, 2), intArrayOf(4, 3, 3, 3, 1), intArrayOf(4, 3, 3, 3, 2),
            intArrayOf(4, 3, 3, 3, 2, 1), intArrayOf(4, 3, 3, 3, 2, 1), intArrayOf(4, 3, 3, 3, 2, 1, 1),
            intArrayOf(4, 3, 3, 3, 2, 1, 1), intArrayOf(4, 3, 3, 3, 2, 1, 1, 1), intArrayOf(4, 3, 3, 3, 2, 1, 1, 1),
            intArrayOf(4, 3, 3, 3, 2, 1, 1, 1, 1), intArrayOf(4, 3, 3, 3, 3, 1, 1, 1, 1),
            intArrayOf(4, 3, 3, 3, 3, 2, 1, 1, 1), intArrayOf(4, 3, 3, 3, 3, 2, 2, 1, 1),
        )
        val HALF = listOf(
            intArrayOf(2), intArrayOf(2), intArrayOf(3), intArrayOf(3), intArrayOf(4, 2), intArrayOf(4, 2),
            intArrayOf(4, 3), intArrayOf(4, 3), intArrayOf(4, 3, 2), intArrayOf(4, 3, 2), intArrayOf(4, 3, 3),
            intArrayOf(4, 3, 3), intArrayOf(4, 3, 3, 1), intArrayOf(4, 3, 3, 1), intArrayOf(4, 3, 3, 2),
            intArrayOf(4, 3, 3, 2), intArrayOf(4, 3, 3, 3, 1), intArrayOf(4, 3, 3, 3, 1), intArrayOf(4, 3, 3, 3, 2),
            intArrayOf(4, 3, 3, 3, 2),
        )
    }
}
