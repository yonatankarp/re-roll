package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import kotlin.test.Test
import kotlin.test.assertEquals

// A plugin that is not installed is the problem of the plugin that requires it, and its own when it is the one
// asked for.
class SelectionMissingTest {
    @Test
    fun `a run of a plugin that is not installed is missing that plugin`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("expansion"))
        val expected = listOf(Missing(id("the-mill"), id("the-mill")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // No rule system is installed either, and nobody asks: no plugin loaded to name one.
    @Test
    fun `no rule system is looked for when no plugin loads`() {
        // Given
        val expected = listOf(Missing(id("the-mill"), id("the-mill")))

        // When
        val actual = runOf("the-mill", installed = emptyList(), systems = emptyList()).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a required plugin that is not installed is found for the plugin that requires it`() {
        // Given
        val installed = listOf(plugin("the-mill", requires = version1Of("bestiary")))
        val expected = listOf(Missing(id("the-mill"), id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary, the expansion and the homebrew, and one of the three is not installed.
    @Test
    fun `a missing plugin is found whichever of three requirements it is`() {
        // Given
        val mill = plugin("the-mill", requires = version1Of("bestiary", "expansion", "homebrew"))
        val missing = listOf("bestiary", "expansion", "homebrew")
        val expected = missing.associateWith { listOf(Missing(id("the-mill"), id(it))) }

        // When
        val actual = missing.associateWith { gone ->
            runOf("the-mill", listOf(mill) + (missing - gone).map { plugin(it) }).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `missing plugins are found in order of their ids however the plugin lists them`() {
        // Given
        val installed = listOf(plugin("the-mill", requires = version1Of("homebrew", "expansion", "bestiary")))
        val expected = listOf(
            Missing(id("the-mill"), id("bestiary")),
            Missing(id("the-mill"), id("expansion")),
            Missing(id("the-mill"), id("homebrew")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin missing two levels down is found for the plugin in between`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion")),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = listOf(Missing(id("expansion"), id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing plugin is found once for each time it is required`() {
        // Given
        val installed = listOf(plugin("the-mill", requires = version1Of("bestiary", "bestiary")))
        val expected = listOf(Missing(id("the-mill"), id("bestiary")), Missing(id("the-mill"), id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the expansion and the wilderness, and the expansion the wilderness. The expansion's
    // requirements are followed before the mill's next one.
    @Test
    fun `a plugin two others miss is found for the deeper one first`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion", "wilderness")),
            plugin("expansion", requires = version1Of("wilderness")),
        )
        val expected = listOf(Missing(id("expansion"), id("wilderness")), Missing(id("the-mill"), id("wilderness")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }
}
