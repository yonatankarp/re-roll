package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun dice() = SeededDice(RngState.fromSeed("coin"))

class GameSystemTest {
    // Rule: a story maps each outcome key to what happens next, so a check must come out as one of the system's
    // keys. A group is a story's shorthand for several keys, not a result.
    @Test
    fun aCheckComesOutAsOneOfTheSystemsOutcomes() {
        // Given
        val keys = listOf("heads", "edge", "tails")
        val expected = keys.associateWith { it }
        val strays = listOf("rim", "either", "Tails")
        val expectedRefusals = strays.associateWith { "System coin: \"$it\" is not one of its outcomes" }

        // When
        val actual = keys.associateWith { CoinSystem(it).resolveCheck(Toss, dice()).outcome.value }
        val actualRefusals = strays.associateWith { stray ->
            assertFailsWith<IllegalStateException> { CoinSystem(stray).resolveCheck(Toss, dice()) }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    // TypeScript nextDecision returns null when the system waits on nothing; a system with no turns need not say so.
    @Test
    fun aSystemWaitsOnNoDecisionUnlessItSaysSo() {
        // Given
        val expected: Decision? = null

        // When
        val actual = CoinSystem("heads").nextDecision(Tossed)

        // Then
        assertEquals(expected, actual)
    }
}
