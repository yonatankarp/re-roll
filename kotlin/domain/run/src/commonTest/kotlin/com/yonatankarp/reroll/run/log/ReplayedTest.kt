package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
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

    // Made apart, from parts that are equal and not the same.
    @Test
    fun `two replays that end alike with the same log are equal`() {
        // Given
        val expected = Replayed.Played(theEnd(), theLog())

        // When
        val actual = Replayed.Played(theEnd(), theLog())

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of the replay alone: where it ended, or its log.
    @Test
    fun `a replay differs from one that ends elsewhere or logs anything else`() {
        // Given
        val replayed = Replayed.Played(theEnd(), theLog())
        val others = mapOf(
            "ended a turn earlier" to Replayed.Played(house.turnsOf("hallway", "0").last().state, theLog()),
            "one entry fewer" to Replayed.Played(theEnd(), theLog().dropLast(1)),
            "its entries in another order" to Replayed.Played(theEnd(), theLog().reversed()),
        )
        val expected = mapOf(
            "ended a turn earlier" to false,
            "one entry fewer" to false,
            "its entries in another order" to false,
        )

        // When
        val actual = others.mapValues { (_, other) -> replayed == other }

        // Then
        assertEquals(expected, actual)
    }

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
}
