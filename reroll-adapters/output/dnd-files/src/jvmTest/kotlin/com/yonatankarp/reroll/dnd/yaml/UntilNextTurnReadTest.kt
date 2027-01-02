package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Advantage until its user's next turn plays only as Reckless Attack writes it: free, once a turn, before the action and
// on its user alone, with one ability. Written any other way the activation is left out and told.

private const val WITH_STRENGTH = "{ kind: advantage, on: attacks, ability: str }"

private fun aDecision(
    modifier: String = WITH_STRENGTH,
    cost: String = "[]",
    targeting: String = "{ self: true }",
    timing: String = "oncePerTurn: true, beforeAction: true",
): FeatureEntry = aFeatureWith(
    "activations: [{ cost: $cost, $timing, targeting: $targeting, resolution: { kind: automatic, effects: " +
        "[{ kind: modifier, modifier: $modifier, duration: { until: yourNextTurnStart } }] } }]",
)

/** How many activations [read] plays, and whether anything of it is told. */
private fun playedAndTold(read: FeatureEntry): Pair<Int, Boolean> = read.activations.size to read.notPlayed.isNotEmpty()

private const val LEFT_OUT = 0

class UntilNextTurnReadTest {
    @Test
    fun `a decision written as reckless attack's plays whole`() {
        // Given
        val expected = 1 to false

        // When
        val actual = playedAndTold(aDecision())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one not decided before the action is told`() {
        // Given
        val expected = LEFT_OUT to true

        // When
        val actual = playedAndTold(aDecision(timing = "oncePerTurn: true"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that costs a bonus action is told`() {
        // Given
        val expected = LEFT_OUT to true

        // When
        val actual = playedAndTold(aDecision(cost = "[bonusAction]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one for an ally is told`() {
        // Given
        val expected = LEFT_OUT to true

        // When
        val actual = playedAndTold(aDecision(targeting = "{ creatures: 1, range: 5, side: ally }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on ability checks until the next turn is told`() {
        // Given
        val expected = LEFT_OUT to true

        // When
        val actual = playedAndTold(aDecision(modifier = "{ kind: advantage, on: checks, ability: str }"))

        // Then
        assertEquals(expected, actual)
    }
}
