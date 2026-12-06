package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

class CantripTierTest {
    @Test
    fun `a cantrip grows at levels five, eleven and seventeen`() {
        // Given: each level on either side of a step, and the first and the last
        val table = listOf(
            1 to CantripTier.BelowFive,
            4 to CantripTier.BelowFive,
            5 to CantripTier.FromFive,
            10 to CantripTier.FromFive,
            11 to CantripTier.FromEleven,
            16 to CantripTier.FromEleven,
            17 to CantripTier.FromSeventeen,
            20 to CantripTier.FromSeventeen,
        )
        val expected = table.map { (_, tier) -> tier }

        // When
        val actual = table.map { (level, _) -> CantripTier.at(Level.of(level)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each tier adds one more upgrade than the last`() {
        // Given
        val expected = listOf(0, 1, 2, 3)

        // When
        val actual = CantripTier.entries.map { it.upgrades }

        // Then
        assertEquals(expected, actual)
    }
}
