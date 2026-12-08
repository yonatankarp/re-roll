package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

class ClosingTest {
    @Test
    fun `an ending is closed by its title alone`() {
        // Given
        val expected = Closing("Home Again", null)

        // When
        val actual = Closing.of(EndReason.Ending, "Home Again", playerDied = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending with no title is the end`() {
        // Given
        val expected = Closing("The end", null)

        // When
        val actual = Closing.of(EndReason.Ending, null, playerDied = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end says the story has nothing left to offer`() {
        // Given
        val expected = Closing("A dead end", "The story has no choices left to offer you.")

        // When
        val actual = Closing.of(EndReason.DeadEnd, null, playerDied = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat in which the hero died is the hero's death`() {
        // Given
        val expected = Closing("You have died", "Your story ends here, whatever became of your companions.")

        // When
        val actual = Closing.of(EndReason.Defeat, null, playerDied = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat the hero lived through is the party's fall`() {
        // Given
        val expected = Closing("Your party has fallen", "Nobody is left standing to carry on.")

        // When
        val actual = Closing.of(EndReason.Defeat, null, playerDied = false)

        // Then
        assertEquals(expected, actual)
    }
}
