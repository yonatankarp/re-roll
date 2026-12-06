package com.yonatankarp.reroll.kernel.selection

import kotlin.test.Test
import kotlin.test.assertEquals

// The plugins installed in most of these tests: the bestiary is the base rules, the expansion, the homebrew and the
// wilderness are rules over it, and the mill and the ford are adventures.
class SelectionOrderTest {
    @Test
    fun `a plugin that requires nothing loads alone on the rule system it names`() {
        // Given
        val installed = listOf(plugin("bestiary"))
        val expected = listOf("bestiary")
        val expectedSystem = "coins 1.0.0"

        // When
        val run = runOf("bestiary", installed)
        val actual = run.loaded()
        val actualSystem = run.ruleSystem()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedSystem, actualSystem)
    }

    @Test
    fun `an adventure on expanded rules loads the base rules then the expansion then itself`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion")),
            plugin("the-ford", requires = version1Of("bestiary")),
            plugin("bestiary"),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = listOf("bestiary", "expansion", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    // The same four plugins. The ford requires the bestiary alone, so neither the mill nor the expansion loads.
    @Test
    fun `a run loads nothing that the plugin asked for does not require`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion")),
            plugin("the-ford", requires = version1Of("bestiary")),
            plugin("bestiary"),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = listOf("bestiary", "the-ford")

        // When
        val actual = runOf("the-ford", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the plugins a plugin requires load in order of their ids however it lists them`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("wilderness", "expansion", "bestiary")),
            plugin("bestiary"),
            plugin("expansion"),
            plugin("wilderness"),
        )
        val expected = listOf("bestiary", "expansion", "wilderness", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    // A digit sorts before a letter, a hyphen before a full stop, both before a digit, and 10 before 2.
    @Test
    fun `ids are ordered character by character`() {
        // Given
        val tomes = listOf("tome2", "tome10", "tome.x", "tome-x", "tome", "0tome")
        val installed = tomes.map { plugin(it) } + plugin("the-mill", requires = version1Of(*tomes.toTypedArray()))
        val expected = listOf("0tome", "tome", "tome-x", "tome.x", "tome10", "tome2", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the homebrew and the expansion, and each of those the bestiary.
    @Test
    fun `a plugin that two others require loads once before both`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("homebrew", "expansion")),
            plugin("expansion", requires = version1Of("bestiary")),
            plugin("homebrew", requires = version1Of("bestiary")),
            plugin("bestiary"),
        )
        val expected = listOf("bestiary", "expansion", "homebrew", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the expansion and the wilderness, and the expansion the wilderness: by id the expansion
    // would come first.
    @Test
    fun `a plugin loads after what it requires though its id comes first`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion", "wilderness")),
            plugin("expansion", requires = version1Of("wilderness")),
            plugin("wilderness"),
        )
        val expected = listOf("wilderness", "expansion", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin required twice by one plugin loads once`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion", "bestiary", "expansion")),
            plugin("bestiary"),
            plugin("expansion"),
        )
        val expected = listOf("bestiary", "expansion", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }
}
