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
        val expected = Closing("You have died", "Your story ends here, whatever became of your companions.", fallen = true)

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

    @Test
    fun `an ending tells what its run counted one count after another`() {
        // Given
        val expected = Closing("Home Again", null, "3 foes defeated · 1 level gained · 12 gold found")

        // When
        val actual = Closing.of(EndReason.Ending, "Home Again", playerDied = false, THE_RUN_COUNTED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat tells what its run counted as an ending does`() {
        // Given
        val expected = "3 foes defeated · 1 level gained · 12 gold found"

        // When
        val actual = Closing.of(EndReason.Defeat, null, playerDied = true, THE_RUN_COUNTED).tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end tells what its run counted as an ending does`() {
        // Given
        val expected = "3 foes defeated · 1 level gained · 12 gold found"

        // When
        val actual = Closing.of(EndReason.DeadEnd, null, playerDied = false, THE_RUN_COUNTED).tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a single count is told alone`() {
        // Given
        val expected = "3 foes defeated"

        // When
        val actual = Closing.of(EndReason.Ending, "Home Again", playerDied = false, listOf("3 foes defeated")).tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that counted nothing tells no tally`() {
        // Given
        val expected: String? = null

        // When
        val actual = Closing.of(EndReason.Ending, "Home Again", playerDied = false, emptyList()).tally

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_RUN_COUNTED = listOf("3 foes defeated", "1 level gained", "12 gold found")
    }
}
