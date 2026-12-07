package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.action.KnownAction
import kotlin.test.Test
import kotlin.test.assertEquals

class MultiattackSentenceTest {
    @Test
    fun `a stat block with no text has no routines but keeps its count`() {
        // Given
        val expected = 2 to null

        // When
        val stats = SrdMonsters.apparatusOfTheCrab.stats()
        val actual = stats.multiattack to stats.routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sentence is found only under a heading written as multiattack`() {
        // Given
        val beast = aBeast(2, "Rend", text = "MULTIATTACK. The bear makes TWO rend attacks.")
        val expected: Map<KnownAction.Id, List<KnownAction.Id>>? = null

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a full stop with no space after it does not end the sentence`() {
        // Given
        val beast = aBeast(
            3, "Bite", "Claw",
            text = "Multiattack. The beast makes two Claw attacks.Then one Bite attack. Bite.",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(1), place(1)),
            place(1) to listOf(place(0), place(1), place(1)),
        )

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sentence broken over lines and spaces is read as one`() {
        // Given
        val beast = aBeast(
            3, "Bite", "Claw", "Sting",
            text = "Multiattack.  The beast makes one Bite attack and uses Claw or Sting\nfor the others. Bite.",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(1), place(2)),
            place(1) to listOf(place(0), place(1), place(2)),
            place(2) to listOf(place(0), place(2), place(1)),
        )

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tab after the heading is read as a space`() {
        // Given
        val beast = aBeast(2, "Claw", text = "Multiattack.\tIt makes two Claw attacks. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sentence ends at its first full stop followed by a space`() {
        // Given: a later sentence counts a Claw attack, which is not the Multiattack's
        val beast = aBeast(
            2, "Bite", "Claw",
            text = "Multiattack. The beast makes two Bite attacks. Claw. A hit makes one Claw attack more. x",
        )
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
