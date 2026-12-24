package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The unicorn's glade from its seed, at the first answer whose moment plays a Legendary Action, as this game recorded
// it: the board, the cues and the lines told are those recorded.
class RecordedLegendaryActionTest {
    @Test
    fun `the board as the unicorn takes its charging horn is shown as recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("combat")

        // When
        val actual = theGlade.combat.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the unicorn's charging horn plays as recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("cues")

        // When
        val actual = theGlade.cues.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the lines told as the unicorn takes its charging horn are those recorded`() {
        // Given
        val expected = recordedInTheGlade("combat-legendary").at("lines")

        // When
        val actual = theGlade.lines.map { mapOf("kind" to it.kind.name, "text" to it.text) }

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }
}
