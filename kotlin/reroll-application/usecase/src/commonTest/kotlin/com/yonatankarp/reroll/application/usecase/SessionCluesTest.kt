package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Noticing
import com.yonatankarp.reroll.application.fixtures.STABLES
import com.yonatankarp.reroll.application.fixtures.THE_LEDGER
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.said
import com.yonatankarp.reroll.application.fixtures.scene
import com.yonatankarp.reroll.application.fixtures.theStablesShelf
import kotlin.test.Test
import kotlin.test.assertEquals

// The stables under d6 from s1, where reading the ledger at the gate finds a clue of the smuggling before the story
// goes on to the yard.
class SessionCluesTest {
    private val gate = "The stable gate hangs open."
    private val yard = "The yard is muddy and still."

    @Test
    fun `a clue found is told in the systems words before the scene it leads to`() {
        // Given
        val expected = listOf(said("You notice: $THE_LEDGER"), scene(yard))

        // When
        val actual = aRunOf(STABLES, "s1", shelf = theStablesShelf(Noticing)).answering("0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a system with no words for a clue found tells none`() {
        // Given
        val expected = listOf(scene(yard))

        // When
        val actual = aRunOf(STABLES, "s1", shelf = theStablesShelf()).answering("0").lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the story keeps each clue found since the run began`() {
        // Given
        val expected = listOf(scene(gate), said("You notice: $THE_LEDGER"), scene(yard))

        // When
        val actual = aRunOf(STABLES, "s1", shelf = theStablesShelf(Noticing)).answering("0").story

        // Then
        assertEquals(expected, actual)
    }
}
