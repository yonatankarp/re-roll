package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Inputs no run of the house from hallway could have been played from: those that do not begin with one start are a
// mistake, and an answer the run refuses ends the replay, refused as it was. The house waits first on the hallway's
// choice, and ends after three answers.
class ReplayRefusedTest {
    private val house = Game(D6System, hauntedHouse)
    private val toTheEnd = house.logOf("hallway", "0", "0", "0").map { it.input }

    private fun replayed(inputs: List<Input>) = house.replay(Seed("hallway"), inputs)

    @Test
    fun `a replay of no inputs is refused as not beginning with the start`() {
        // Given
        val expected = "A replay must begin with start"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { replayed(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay that begins with an answer is refused as not beginning with the start`() {
        // Given
        val expected = "A replay must begin with start"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { replayed(toTheEnd.drop(1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay that starts twice is refused as starting the run again`() {
        // Given
        val expected = "A run can only start once"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { replayed(listOf(NOTHING_CHOSEN, NOTHING_CHOSEN)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay with a start after its answers is refused as starting the run again`() {
        // Given
        val expected = "A run can only start once"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { replayed(toTheEnd.take(2) + NOTHING_CHOSEN) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay that answers another decision than the one waiting is refused naming both`() {
        // Given
        val inputs = listOf(NOTHING_CHOSEN, Input.Answer("scene:cellar", Option.Id("0")))
        val expected = Replayed.Refused(Step.Refused.AnotherWaiting("scene:hallway", "scene:cellar"))

        // When
        val actual = replayed(inputs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay that answers with an option not offered is refused naming the option`() {
        // Given
        val inputs = listOf(NOTHING_CHOSEN, Input.Answer("scene:hallway", Option.Id("9")))
        val expected = Replayed.Refused(Step.Refused.NotOffered(Option.Id("9")))

        // When
        val actual = replayed(inputs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay that answers after the adventure has ended is refused as nothing waits`() {
        // Given
        val inputs = toTheEnd + Input.Answer("scene:hallway", Option.Id("0"))
        val expected = Replayed.Refused(Step.Refused.NothingWaiting)

        // When
        val actual = replayed(inputs)

        // Then
        assertEquals(expected, actual)
    }
}
