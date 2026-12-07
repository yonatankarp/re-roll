package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The dice a companion is made with, in the order drawn: its class among four, its species among two, its background
// among four, a draw among one for each of the five scores it places and for its increase, then one for each pick its
// first level asks, among what it prefers when any is on offer.
class CompanionDrawsTest {
    @Test
    fun `a rogue's skills draw among fewer each time, its expertise among the same six, its masteries among those it starts with`() {
        // Given
        val expected = rollsOf("2/4 1/2 0/4 0/1 0/1 0/1 0/1 0/1 0/1 8/9 5/8 1/7 5/6 4/6 1/6 0/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric draws its one cantrip among one, then no more, and its order among the one it prefers`() {
        // Given
        val expected = rollsOf("0/4 1/2 3/4 0/1 0/1 0/1 0/1 0/1 0/1 3/5 0/4 0/1 0/5 3/4 0/3 0/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard draws two cantrips, then passes over the third its list has none left for`() {
        // Given
        val expected = rollsOf("3/4 0/2 2/4 0/1 0/1 0/1 0/1 0/1 0/1 3/5 0/4 1/2 0/1 2/4 1/3 1/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-3")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter's third mastery is drawn among every weapon it may master once its own two are taken`() {
        // Given
        val expected = rollsOf("1/4 1/2 1/4 0/1 0/1 0/1 0/1 0/1 0/1 4/9 4/8 0/2 0/2 0/1 4/36")

        // When
        val actual = drawsMakingTheAllyOn("comp-21")

        // Then
        assertEquals(expected, actual)
    }
}
