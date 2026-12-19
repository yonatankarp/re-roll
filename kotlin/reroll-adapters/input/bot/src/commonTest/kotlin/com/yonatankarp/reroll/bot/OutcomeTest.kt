package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.Outcome.Ended.Replay
import com.yonatankarp.reroll.bot.fixtures.scene
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OutcomeTest {
    private val inn = scene("inn")
    private val been = setOf(inn)

    @Test
    fun `a dead end is no way for a run to end`() {
        // Given
        val expected = "A run that came to a dead end is stuck, not ended"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Outcome.Ended(EndReason.DeadEnd, inn, been, Replay.Same)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a run that ended and played the same again did not fail`() {
        // Given
        val outcomes = listOf(
            Outcome.Ended(EndReason.Ending, inn, been, Replay.Same),
            Outcome.Ended(EndReason.Defeat, inn, been, Replay.Same),
            Outcome.Ended(EndReason.Ending, inn, been, Replay.Diverged),
            Outcome.Ended(EndReason.Defeat, inn, been, Replay.Refused("Unknown option \"1z\"")),
            Outcome.DeadEnd(inn, been),
            Outcome.TooLong(inn, been),
            Outcome.Broke("No such foe"),
        )
        val expected = listOf(false, false, true, true, true, true, true)

        // When
        val actual = outcomes.map { it.failed }

        // Then
        assertEquals(expected, actual)
    }
}
