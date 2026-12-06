package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val STOPPED = RngState.fromSeed("crossing:rolled")

/** A d6 and a pick of one of three, rolled in that order. */
private fun aD6ThenAPick() = listOf(Dice.Roll(6, 4), Dice.Roll(3, 1))

class RunEventEqualityTest {
    // Each pair is made apart, from parts that are equal and not the same.
    @Test
    fun `two run events that say the same are equal`() {
        // Given
        val pairs = mapOf(
            "a run started" to (RunEvent.RunStarted(aRunOnTheFerry()) to RunEvent.RunStarted(aRunOnTheFerry())),
            "dice rolled" to
                (RunEvent.DiceRolled(aD6ThenAPick(), STOPPED) to RunEvent.DiceRolled(aD6ThenAPick(), STOPPED)),
            "a frame pushed" to
                (RunEvent.FramePushed(round("rats", "rat")) to RunEvent.FramePushed(round("rats", "rat"))),
        )
        val expected = pairs.mapValues { true }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of an event alone.
    @Test
    fun `a run event differs from one that says anything else`() {
        // Given
        val pairs = mapOf(
            "a run started elsewhere" to
                (
                    RunEvent.RunStarted(aRunOnTheFerry()) to
                        RunEvent.RunStarted(aRunOnTheFerry(system = luck("player" to 2)))
                    ),
            "the rolls the other way round" to
                (
                    RunEvent.DiceRolled(aD6ThenAPick(), STOPPED) to
                        RunEvent.DiceRolled(aD6ThenAPick().reversed(), STOPPED)
                    ),
            "one roll fewer" to
                (RunEvent.DiceRolled(aD6ThenAPick(), STOPPED) to RunEvent.DiceRolled(aD6ThenAPick().take(1), STOPPED)),
            "the dice stopped elsewhere" to (
                RunEvent.DiceRolled(aD6ThenAPick(), STOPPED) to
                    RunEvent.DiceRolled(aD6ThenAPick(), RngState.fromSeed("shore:rolled"))
                ),
            "another frame pushed" to
                (RunEvent.FramePushed(round("rats", "rat")) to RunEvent.FramePushed(enterScene("ferry"))),
        )
        val expected = pairs.mapValues { false }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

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
