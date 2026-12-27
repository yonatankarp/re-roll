package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A defeat band holds the defeats of an adventure's runs from its low to its high percent, both included, counted
// exactly; the rate is told to one decimal place.
class DefeatBandTest {
    private fun aBand(low: Int, high: Int) = DefeatBand(PluginId.of("goblin-ambush"), Option.Id("normal"), low, high)

    @Test
    fun `defeats at the top of the band hold and one more misses`() {
        // Given
        val band = aBand(0, 15)
        val expected = listOf(true, false)

        // When
        val actual = listOf(30, 31).map { band.holds(it, 200) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defeats at the bottom of the band hold and one fewer misses`() {
        // Given
        val band = aBand(10, 20)
        val expected = listOf(true, false)

        // When
        val actual = listOf(20, 19).map { band.holds(it, 200) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rate a hair over the top misses though it reads as the top`() {
        // Given
        val band = aBand(0, 5)
        val expected = false

        // When
        val actual = band.holds(201, 4000)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rate past the top by less than a hundredth of a run misses`() {
        // Given
        val band = aBand(0, 3)
        val expected = false

        // When
        val actual = band.holds(1, 33)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a band that runs downwards or past every run is refused`() {
        // Given
        val expected = listOf(
            "A defeat band runs from 0 to 100 percent, not 10 to 5",
            "A defeat band runs from 0 to 100 percent, not -1 to 5",
            "A defeat band runs from 0 to 100 percent, not 0 to 101",
        )

        // When
        val actual = listOf(10 to 5, -1 to 5, 0 to 101).map { (low, high) ->
            assertFailsWith<IllegalArgumentException> { aBand(low, high) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rate is told to a tenth of a percent with a half rounded up`() {
        // Given
        val table = listOf(
            Triple(0, 200, "0.0"),
            Triple(1, 200, "0.5"),
            Triple(1, 8, "12.5"),
            Triple(1, 3, "33.3"),
            Triple(2, 3, "66.7"),
            Triple(1, 400, "0.3"),
            Triple(1, 6, "16.7"),
            Triple(200, 200, "100.0"),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (defeats, runs, _) -> percent(defeats, runs) }

        // Then
        assertEquals(expected, actual)
    }
}
