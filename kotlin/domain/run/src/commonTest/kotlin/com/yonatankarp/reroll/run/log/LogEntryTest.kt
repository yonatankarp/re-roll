package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

private val TO_THE_CELLAR = Input.Answer("scene:hallway", Option.Id("0"))

// The hallway's first choice taken, and what it brought about.
private fun downToTheCellar() = listOf(pushed(resolveChoice("hallway", "0")), popped, story(entered("cellar-door")))

class LogEntryTest {
    // Made apart, from parts that are equal and not the same.
    @Test
    fun `two entries of the same input and the same events are equal`() {
        // Given
        val expected = LogEntry(TO_THE_CELLAR, downToTheCellar())

        // When
        val actual = LogEntry(Input.Answer("scene:hallway", Option.Id("0")), downToTheCellar())

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of the entry alone: its input, an event, their order, or one event fewer.
    @Test
    fun `an entry differs from one with any other input or events`() {
        // Given
        val entry = LogEntry(TO_THE_CELLAR, downToTheCellar())
        val others = mapOf(
            "the start" to LogEntry(NOTHING_CHOSEN, downToTheCellar()),
            "another event" to LogEntry(TO_THE_CELLAR, downToTheCellar().dropLast(1) + story(entered("hallway"))),
            "the events in another order" to LogEntry(TO_THE_CELLAR, downToTheCellar().reversed()),
            "one event fewer" to LogEntry(TO_THE_CELLAR, downToTheCellar().drop(1)),
        )
        val expected = mapOf(
            "the start" to false,
            "another event" to false,
            "the events in another order" to false,
            "one event fewer" to false,
        )

        // When
        val actual = others.mapValues { (_, other) -> entry == other }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry keeps its events when the callers list changes`() {
        // Given
        val given = downToTheCellar().toMutableList()
        val entry = LogEntry(TO_THE_CELLAR, given)
        val expected = downToTheCellar()

        // When
        given.reverse()
        given += pushed(DIRECTOR)
        val actual = entry.events

        // Then
        assertEquals(expected, actual)
    }
}
