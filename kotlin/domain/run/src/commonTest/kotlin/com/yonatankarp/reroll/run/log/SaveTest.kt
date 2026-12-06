package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.D6
import com.yonatankarp.reroll.run.fixtures.THE_HOUSE
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves of the house from hallway: after its start, and after its first two answers.
class SaveTest {
    private val house = Game(D6System, hauntedHouse)
    private fun theLog() = house.logOf("hallway", "0", "0")

    // Made apart, from parts that are equal and not the same.
    @Test
    fun `two saves of the same run with the same log are equal`() {
        // Given
        val expected = Save(Save.Header(D6, THE_HOUSE, Seed("hallway")), theLog())

        // When
        val actual = Save(Save.Header(PluginId.of("d6"), PluginId.of("haunted-house"), Seed("hallway")), theLog())

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of the save alone: its rule system, adventure or seed, or its log.
    @Test
    fun `a save differs from one of any other run or log`() {
        // Given
        val save = aSaveOf(theLog())
        val others = mapOf(
            "another rule system" to aSaveOf(theLog(), system = PluginId.of("other")),
            "another adventure" to aSaveOf(theLog(), adventure = PluginId.of("goblin-ambush")),
            "another seed" to aSaveOf(theLog(), seed = Seed("letter")),
            "one entry fewer" to aSaveOf(theLog().dropLast(1)),
            "its entries in another order" to aSaveOf(theLog().reversed()),
            "another entry" to aSaveOf(theLog().dropLast(1) + house.logOf("hallway", "1").last()),
        )
        val expected = mapOf(
            "another rule system" to false,
            "another adventure" to false,
            "another seed" to false,
            "one entry fewer" to false,
            "its entries in another order" to false,
            "another entry" to false,
        )

        // When
        val actual = others.mapValues { (_, other) -> save == other }

        // Then
        assertEquals(expected, actual)
    }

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
}
