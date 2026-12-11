package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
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
