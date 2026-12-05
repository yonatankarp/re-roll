package com.yonatankarp.reroll.dnd.health

import com.yonatankarp.reroll.dnd.health.Wounds.Bloodied
import com.yonatankarp.reroll.dnd.health.Wounds.Down
import com.yonatankarp.reroll.dnd.health.Wounds.Unhurt
import com.yonatankarp.reroll.dnd.health.Wounds.Wounded
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d3.ts (wounds).
class WoundsTest {
    private class Row(val maxHp: Int, val expected: List<Wounds>)

    @Test
    fun aCreatureLooksWoundedAboveHalfItsHitPointsAndBloodiedAtHalfOrLess() {
        // Given: for each Hit Point maximum, how it looks at every Hit Point from -1 to one past the maximum
        val table = listOf(
            Row(maxHp = 0, expected = listOf(Down, Down, Unhurt)),
            Row(maxHp = 1, expected = listOf(Down, Down, Unhurt, Unhurt)),
            Row(maxHp = 2, expected = listOf(Down, Down, Bloodied, Unhurt, Unhurt)),
            Row(
                maxHp = 7,
                expected = listOf(
                    Down, Down, Bloodied, Bloodied, Bloodied, Wounded, Wounded, Wounded, Unhurt, Unhurt,
                ),
            ),
            Row(
                maxHp = 10,
                expected = listOf(
                    Down, Down, Bloodied, Bloodied, Bloodied, Bloodied, Bloodied, Wounded, Wounded, Wounded, Wounded,
                    Unhurt, Unhurt,
                ),
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row -> (-1..row.maxHp + 1).map { hp -> Wounds.of(hp, row.maxHp) } }

        // Then
        assertEquals(expected, actual)
    }
}
