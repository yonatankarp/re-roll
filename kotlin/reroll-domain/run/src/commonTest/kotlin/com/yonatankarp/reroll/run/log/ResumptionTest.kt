package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.D6
import com.yonatankarp.reroll.run.fixtures.hauntedHouse
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val ANOTHER_SYSTEM = PluginId.of("other")

// What came of taking a saved run of the house up again, and why one was refused.
class ResumptionTest {
    private val house = Game(D6System, hauntedHouse)
    private fun atTheCellarDoor() = house.turnsOf("hallway", "0", "0").last().state

    // Each pair is made apart, from parts that are equal and not the same.
    @Test
    fun `two resumptions that come to the same are equal`() {
        // Given
        val pairs = mapOf(
            "resumed at the same place" to
                (Resumption.Resumed(atTheCellarDoor()) to Resumption.Resumed(atTheCellarDoor())),
            "refused for the same findings" to (
                Resumption.Refused(listOf(Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, D6))) to
                    Resumption.Refused(listOf(Resumption.Finding.AnotherSystem(PluginId.of("other"), PluginId.of("d6"))))
                ),
        )
        val expected = mapOf("resumed at the same place" to true, "refused for the same findings" to true)

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part alone.
    @Test
    fun `a resumption differs from one that comes to anything else`() {
        // Given
        val refused = Resumption.Refused(listOf(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice))
        val pairs = mapOf(
            "resumed elsewhere" to (
                Resumption.Resumed(atTheCellarDoor()) to
                    Resumption.Resumed(house.turnsOf("hallway", "0").last().state)
                ),
            "refused for one finding fewer" to
                (refused to Resumption.Refused(listOf(Resumption.Finding.NoRunStart))),
            "refused for the findings in another order" to
                (refused to Resumption.Refused(listOf(Resumption.Finding.StartedTwice, Resumption.Finding.NoRunStart))),
            "made under another system" to (
                Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, D6) to
                    Resumption.Finding.AnotherSystem(PluginId.of("croupier"), D6)
                ),
            "played under another system" to (
                Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, D6) to
                    Resumption.Finding.AnotherSystem(ANOTHER_SYSTEM, PluginId.of("croupier"))
                ),
        )
        val expected = mapOf(
            "resumed elsewhere" to false,
            "refused for one finding fewer" to false,
            "refused for the findings in another order" to false,
            "made under another system" to false,
            "played under another system" to false,
        )

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refusal keeps its findings when the callers list changes`() {
        // Given
        val given = mutableListOf<Resumption.Finding>(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice)
        val refused = Resumption.Refused(given)
        val expected = listOf(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice)

        // When
        given.reverse()
        given.removeLast()
        val actual = refused.findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cannot be refused for nothing`() {
        // Given
        val expected = "A save is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Resumption.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the system being played cannot be found to be of another`() {
        // Given
        val expected = "A save of the system being played is of no other"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Resumption.Finding.AnotherSystem(D6, D6) }.message

        // Then
        assertEquals(expected, actual)
    }
}
