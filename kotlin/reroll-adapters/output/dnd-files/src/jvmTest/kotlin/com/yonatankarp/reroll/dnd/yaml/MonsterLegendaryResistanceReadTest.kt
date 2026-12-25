package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Legendary Resistance is read as its uses a day, and its higher count in the monster's lair, no fewer,
// which plays in a fight fought in that lair.
class MonsterLegendaryResistanceReadTest {
    @Test
    fun `legendary resistance is read as its uses a day and its count in its lair`() {
        // Given
        val expected = Monster.LegendaryResistance(3, inLair = 4)

        // When
        val actual = aMonsterWith("legendaryResistance: { perDay: 3, inLair: 4 }").monster.legendaryResistance

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that prints no legendary resistance has none`() {
        // Given
        val expected: Monster.LegendaryResistance? = null

        // When
        val actual = aMonsterWith().monster.legendaryResistance

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair count as high as the count a day is read`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfAMonsterWith("legendaryResistance: { perDay: 3, inLair: 3 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair count lower than the count a day is refused`() {
        // Given
        val expected = listOf("0.legendaryResistance.inLair: must be at least 3")

        // When
        val actual = toldOfAMonsterWith("legendaryResistance: { perDay: 3, inLair: 2 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no uses a day are refused`() {
        // Given
        val expected = listOf("0.legendaryResistance.perDay: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("legendaryResistance: { perDay: 0 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `legendary resistance with no uses a day written is refused`() {
        // Given
        val expected = listOf("0.legendaryResistance.perDay: missing, expected a number")

        // When
        val actual = toldOfAMonsterWith("legendaryResistance: { inLair: 4 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's stat blocks with legendary resistance read it, by their uses a day`() {
        // Given: the 32 srd52 stat blocks that print it, three times a day, four times or six
        val expected = mapOf(3 to 17, 4 to 14, 6 to 1)

        // When
        val actual = shippedIds("monsters").mapNotNull { shipped<MonsterEntry>(it.toString()).monster.legendaryResistance?.perDay }
            .groupingBy { it }.eachCount()

        // Then
        assertEquals(expected, actual)
    }
}
