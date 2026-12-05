package com.yonatankarp.reroll.dnd.progression

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d1.ts (proficiencyBonus).
class LevelTest {
    @Test
    fun theProficiencyBonusStepsUpAtLevelsFiveNineThirteenAndSeventeen() {
        // Given
        val table = listOf(
            1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 3, 6 to 3, 7 to 3, 8 to 3, 9 to 4, 10 to 4,
            11 to 4, 12 to 4, 13 to 5, 14 to 5, 15 to 5, 16 to 5, 17 to 6, 18 to 6, 19 to 6, 20 to 6,
        )
        val expected = table.map { (_, bonus) -> bonus }

        // When
        val actual = table.map { (level, _) -> Level.parse(level)?.proficiencyBonus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aLevelBelowOneOrAboveTwentyIsNotRead() {
        // Given
        val refused = listOf(0, 21, -1, Int.MIN_VALUE, Int.MAX_VALUE)
        val expected = refused.map<Int, Level?> { null }

        // When
        val actual = refused.map(Level::parse)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun askingOutrightForALevelThatCannotBeFails() {
        // Given
        val expected = "A level is 1 to 20, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Level.of(0) }

        // Then
        assertEquals(expected, actual.message)
    }
}
