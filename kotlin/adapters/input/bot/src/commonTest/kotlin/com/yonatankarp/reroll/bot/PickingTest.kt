package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.Trail
import com.yonatankarp.reroll.bot.fixtures.aBotOn
import com.yonatankarp.reroll.bot.fixtures.aLineOfForks
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.reported
import com.yonatankarp.reroll.bot.fixtures.reversed
import com.yonatankarp.reroll.bot.fixtures.rotated
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// The bot's dice are seeded from the run's seed and `:bot`, and draw once for each decision, below its options' count.
// The draws for the seeds `bot-0` to `bot-2` and `trail-7` are those dice's, read off the old bot's.
class PickingTest {
    private fun answersOn(trail: Trail, runs: Int): List<List<Input>> = aBotOn(trail).reported(runs).runs.map { it.inputs }

    private fun line(vararg options: String) =
        inputs(*options.mapIndexed { at, option -> "fork-${at + 1}" to option }.toTypedArray())

    @Test
    fun `each decision is answered with the option the bots dice draw among those offered`() {
        // Given
        val trail = aLineOfForks(3, 5, 2, 7)
        val expected = listOf(line("1a", "2b", "3b", "4a"), line("1b", "2d", "3b", "4e"), line("1c", "2a", "3a", "4b"))

        // When
        val actual = answersOn(trail, runs = 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the options are drawn among in the order they are offered`() {
        // Given
        val trails = listOf(aLineOfForks(3, 5, 2, 7).reversed(), aLineOfForks(3, 5, 2, 7).rotated())
        val expected = listOf(line("1c", "2d", "3a", "4g"), line("1b", "2c", "3a", "4b"))

        // When
        val actual = trails.map { answersOn(it, runs = 1).single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option fewer on offer changes the draw`() {
        // Given
        val trail = aLineOfForks(2, 5, 2, 7)
        val expected = line("1b", "2b", "3b", "4a")

        // When
        val actual = answersOn(trail, runs = 1).single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision of one option is answered with it and still draws`() {
        // Given
        val trail = aLineOfForks(1, 3, 3)
        val expected = line("1a", "2c", "3c")

        // When
        val actual = answersOn(trail, runs = 1).single()

        // Then
        assertEquals(expected, actual)
    }
}
