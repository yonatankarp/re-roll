package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

private val NO_RUN_START = Resumption.Refused(listOf(Resumption.Finding.NoRunStart))
private val STARTED_TWICE = Resumption.Refused(listOf(Resumption.Finding.StartedTwice))

// Saves of the house whose logs were made wrong: a run's log begins with its start, holding the run's start first,
// and holds no other.
class ResumeRefusedTest {
    private val house = Game(D6System, hauntedHouse)
    private val log = house.logOf("hallway", "0", "0")
    private val start = log.first()
    private val answers = log.drop(1)
    private val runStarted = start.events.first()

    @Test
    fun `a save whose log holds nothing is refused as having no run start`() {
        // Given
        val expected = NO_RUN_START

        // When
        val actual = house.resume(aSaveOf(emptyList()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose log begins with an answer is refused as having no run start`() {
        // Given
        val expected = NO_RUN_START

        // When
        val actual = house.resume(aSaveOf(answers))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose first event is not the runs start is refused as having no run start`() {
        // Given
        val save = aSaveOf(listOf(LogEntry(NOTHING_CHOSEN, listOf(story(flagSet("f"))) + start.events)) + answers)
        val expected = NO_RUN_START

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // Its start holds nothing, and the first answer holds the run's start before its own events.
    @Test
    fun `a save whose start holds nothing is refused though its next entry starts the run`() {
        // Given
        val (first, second) = answers
        val save = aSaveOf(
            listOf(LogEntry(NOTHING_CHOSEN, emptyList()), LogEntry(first.input, start.events + first.events), second),
        )
        val expected = NO_RUN_START

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose first entry is an answer holding the runs start is refused as having no run start`() {
        // Given
        val save = aSaveOf(listOf(LogEntry(answers.first().input, start.events)) + answers)
        val expected = NO_RUN_START

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that starts its run again in an answer is refused as started twice`() {
        // Given
        val save = aSaveOf(log + LogEntry(answers.first().input, listOf(runStarted)))
        val expected = STARTED_TWICE

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that starts its run twice in its start is refused as started twice`() {
        // Given
        val save = aSaveOf(listOf(LogEntry(NOTHING_CHOSEN, start.events + runStarted)) + answers)
        val expected = STARTED_TWICE

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with a second start after its answers is refused as started twice though it holds nothing`() {
        // Given
        val save = aSaveOf(log + LogEntry(NOTHING_CHOSEN, emptyList()))
        val expected = STARTED_TWICE

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with a second start between its start and its answers is refused as started twice`() {
        // Given
        val save = aSaveOf(listOf(start, LogEntry(NOTHING_CHOSEN, emptyList())) + answers)
        val expected = STARTED_TWICE

        // When
        val actual = house.resume(save)

        // Then
        assertEquals(expected, actual)
    }
}
