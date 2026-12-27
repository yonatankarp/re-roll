package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// Replays of the house from hallway, after its first two answers.
class ReplayedTest {
    private val house = Game(D6System, hauntedHouse)
    private fun theEnd() = house.turnsOf("hallway", "0", "0").last().state
    private fun theLog() = house.logOf("hallway", "0", "0")

    @Test
    fun `a replay keeps its log when the callers list changes`() {
        // Given
        val given = theLog().toMutableList()
        val replayed = Replayed.Played(theEnd(), given)
        val expected = theLog()

        // When
        given.reverse()
        given.removeLast()
        val actual = replayed.log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a replay keeps an entry its log holds twice`() {
        // Given
        val given = theLog() + theLog().last()
        val expected = given

        // When
        val actual = Replayed.Played(theEnd(), given).log

        // Then
        assertEquals(expected, actual)
    }
}
