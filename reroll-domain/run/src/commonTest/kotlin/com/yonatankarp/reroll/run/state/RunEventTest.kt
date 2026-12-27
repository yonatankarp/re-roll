package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val STOPPED = RngState.fromSeed("crossing:rolled")

/** A d6 and a pick of one of three, rolled in that order. */
private fun aD6ThenAPick() = listOf(Dice.Roll(6, 4), Dice.Roll(3, 1))

class RunEventTest {
    @Test
    fun `rolled dice keep their rolls when the callers list changes`() {
        // Given
        val given = aD6ThenAPick().toMutableList()
        val rolled = RunEvent.DiceRolled(given, STOPPED)
        val expected = aD6ThenAPick()

        // When
        given.reverse()
        given.removeLast()
        val actual = rolled.rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice that rolled nothing are refused`() {
        // Given
        val expected = "Dice that rolled nothing did not roll"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { RunEvent.DiceRolled(emptyList(), STOPPED) }.message

        // Then
        assertEquals(expected, actual)
    }
}
