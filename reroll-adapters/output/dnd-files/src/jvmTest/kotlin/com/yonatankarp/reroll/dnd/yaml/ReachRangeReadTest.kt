package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An activation reaching creatures within 0 feet, no farther than the user's own space, is told at its range and left
// out; a range below 0 is still refused.
class ReachRangeReadTest {
    private fun healingWithin(range: String) =
        "activations: [{ cost: [action], targeting: { creatures: 1, range: $range, side: ally }, " +
            "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 1d4 } }] } }]"

    private val gripWithin0 = "{ name: Grip, activation: { cost: [bonusAction], targeting: { creatures: 1, range: 0, side: ally }, " +
        "resolution: { kind: automatic, effects: [{ kind: tempHp, amount: { bonus: { base: 5 } } }] } } }"

    @Test
    fun `a feature reaching creatures within 0 feet is told at its range`() {
        // Given
        val expected = listOf(NotPlayedYet("activations.0.targeting.range", "range"))

        // When
        val actual = aFeatureWith(healingWithin("0")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature reaching creatures within 0 feet is left out`() {
        // Given
        val expected = 0

        // When
        val actual = aFeatureWith(healingWithin("0")).activations.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a range below 0 feet is refused`() {
        // Given
        val expected = listOf("0.activations.0.targeting.range: must be at least 1")

        // When
        val actual = toldOfAFeatureWith(healingWithin("-5"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's action within 0 feet after its attack is not refused`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, $gripWithin0]")

        // Then
        assertEquals(expected, actual)
    }
}
