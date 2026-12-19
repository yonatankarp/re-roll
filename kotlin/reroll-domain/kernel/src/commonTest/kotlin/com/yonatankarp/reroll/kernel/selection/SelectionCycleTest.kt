package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import kotlin.test.Test
import kotlin.test.assertEquals

// Plugins that require each other in a ring are found where the ring closes: the plugin met again while what it
// requires is still being followed, and the plugin that led back to it.
class SelectionCycleTest {
    @Test
    fun `a plugin cannot require itself`() {
        // Given
        val installed = listOf(plugin("bestiary", requires = version1Of("bestiary")))
        val expected = listOf(Cycle(id("bestiary"), id("bestiary")))

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that requires itself twice is found twice`() {
        // Given
        val installed = listOf(plugin("bestiary", requires = version1Of("bestiary", "bestiary")))
        val expected = listOf(Cycle(id("bestiary"), id("bestiary")), Cycle(id("bestiary"), id("bestiary")))

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two plugins that require each other are found under the one asked for`() {
        // Given
        val installed = listOf(
            plugin("bestiary", requires = version1Of("expansion")),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = mapOf(
            "bestiary" to listOf(Cycle(id("bestiary"), id("expansion"))),
            "expansion" to listOf(Cycle(id("expansion"), id("bestiary"))),
        )

        // When
        val actual = expected.keys.associateWith { runOf(it, installed).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring of three closes at the plugin that leads back to the first`() {
        // Given
        val installed = listOf(
            plugin("bestiary", requires = version1Of("expansion")),
            plugin("expansion", requires = version1Of("homebrew")),
            plugin("homebrew", requires = version1Of("bestiary")),
        )
        val expected = listOf(Cycle(id("bestiary"), id("homebrew")))

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring below the plugin asked for is found under the plugins of the ring`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary")),
            plugin("bestiary", requires = version1Of("expansion")),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = listOf(Cycle(id("bestiary"), id("expansion")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary, the expansion and the homebrew, and the bestiary and the homebrew each other.
    // The ring is met through the bestiary, and the homebrew, when the mill comes to it, has loaded.
    @Test
    fun `a ring between the first and the last of three requirements is found once`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary", "expansion", "homebrew")),
            plugin("bestiary", requires = version1Of("homebrew")),
            plugin("expansion"),
            plugin("homebrew", requires = version1Of("bestiary")),
        )
        val expected = listOf(Cycle(id("bestiary"), id("homebrew")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary and the expansion, and each of them the mill.
    @Test
    fun `two rings through the plugin asked for are both found`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary", "expansion")),
            plugin("bestiary", requires = version1Of("the-mill")),
            plugin("expansion", requires = version1Of("the-mill")),
        )
        val expected = listOf(Cycle(id("the-mill"), id("bestiary")), Cycle(id("the-mill"), id("expansion")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary, which requires the mill, and the wilderness, which is not installed.
    @Test
    fun `what a plugin requires is followed on after a ring is found`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary", "wilderness")),
            plugin("bestiary", requires = version1Of("the-mill")),
        )
        val expected = listOf(Cycle(id("the-mill"), id("bestiary")), Missing(id("the-mill"), id("wilderness")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }
}
