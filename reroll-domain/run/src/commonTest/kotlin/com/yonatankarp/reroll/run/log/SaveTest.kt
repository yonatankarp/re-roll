package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves of the house from hallway: after its start, and after its first two answers.
class SaveTest {
    private val house = Game(D6System, hauntedHouse)
    private fun theLog() = house.logOf("hallway", "0", "0")

    @Test
    fun `a save keeps its log when the callers list changes`() {
        // Given
        val given = theLog().toMutableList()
        val save = aSaveOf(given)
        val expected = theLog()

        // When
        given.reverse()
        given.removeLast()
        val actual = save.log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save keeps an entry its log holds twice`() {
        // Given
        val given = theLog() + theLog().last()
        val expected = given

        // When
        val actual = aSaveOf(given).log

        // Then
        assertEquals(expected, actual)
    }
}
