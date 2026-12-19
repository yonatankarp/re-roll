package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.ECHOING_HALL
import com.yonatankarp.reroll.fixtures.adventure.EMPTY_HALL
import com.yonatankarp.reroll.fixtures.adventure.echoingHall
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.NOTHING_CHOSEN
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.fold
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// The echoing hall from e1: how the scene the run stands in reads.
class SceneTextTest {
    private val hall = Game(D6System, echoingHall)

    @Test
    fun `a run only just started has come to no scene to read`() {
        // Given
        val started = hall.fold(listOf(LogEntry(NOTHING_CHOSEN, hall.turnsOf("e1").single().events.take(1))))
        val expected = null

        // When
        val actual = hall.sceneText(checkNotNull(started))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hall reads as empty on the first visit`() {
        // Given
        val expected = EMPTY_HALL

        // When
        val actual = hall.sceneText(hall.turnsOf("e1").single().state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hall reads as echoing once the party has waited in it`() {
        // Given
        val expected = ECHOING_HALL

        // When
        val actual = hall.sceneText(hall.turnsOf("e1", "0").last().state)

        // Then
        assertEquals(expected, actual)
    }
}
