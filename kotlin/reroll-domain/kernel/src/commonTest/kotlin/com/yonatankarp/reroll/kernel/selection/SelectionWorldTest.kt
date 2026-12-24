package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.NoSystem
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.WorldNeedsSystemPlugin
import kotlin.test.Test
import kotlin.test.assertEquals

// A world plugin holds lore and names no rule system. It is chosen, ordered and held to its version like any plugin,
// may need only worlds, and leaves the run's rule system to the plugins that name one. The tale needs the book, and
// the book its realm, a world plugin.
class SelectionWorldTest {
    private fun theTaleOfTheRealm(realm: String = "1.0.0", realmNeeds: List<Pair<String, String>> = emptyList()) = listOf(
        plugin("tale", requires = version1Of("book")),
        plugin("book", requires = version1Of("realm")),
        world("realm", version = realm, requires = realmNeeds),
    )

    @Test
    fun `a world plugin loads before the plugin that needs it`() {
        // Given
        val expected = listOf("realm", "book", "tale")

        // When
        val actual = runOf("tale", theTaleOfTheRealm()).loaded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that loads a world plugin first plays on the rule system its other plugins name`() {
        // Given
        val systems = listOf(system("tiles", "1.0.0"), system("coins", "1.2.0"))
        val expected = "coins 1.2.0"

        // When
        val actual = runOf("tale", theTaleOfTheRealm(), systems).ruleSystem()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin may need another world plugin`() {
        // Given
        val installed = theTaleOfTheRealm(realmNeeds = version1Of("ages")) + world("ages")
        val expected = listOf("ages", "realm", "book", "tale")

        // When
        val actual = runOf("tale", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin that needs a plugin naming a rule system is refused`() {
        // Given
        val installed = theTaleOfTheRealm(realmNeeds = version1Of("tome", "ages", "tome")) + plugin("tome") + world("ages")
        val expected = listOf(WorldNeedsSystemPlugin(id("realm"), id("tome")))

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin that needs two plugins naming a rule system is refused for each, in order of their ids`() {
        // Given
        val installed = theTaleOfTheRealm(realmNeeds = version1Of("zine", "tome")) + plugin("zine") + plugin("tome")
        val expected = listOf(
            WorldNeedsSystemPlugin(id("realm"), id("tome")),
            WorldNeedsSystemPlugin(id("realm"), id("zine")),
        )

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin missing refuses the run`() {
        // Given
        val installed = theTaleOfTheRealm().dropLast(1)
        val expected = listOf(Missing(id("book"), id("realm")))

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin that needs a plugin not installed is told only as missing it`() {
        // Given
        val installed = theTaleOfTheRealm(realmNeeds = version1Of("ages"))
        val expected = listOf(Missing(id("realm"), id("ages")))

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin of a version the plugin needing it does not take refuses the run`() {
        // Given
        val expected = listOf(RequirementNotMet(id("book"), id("realm"), range("^1"), version("2.0.0")))

        // When
        val actual = runOf("tale", theTaleOfTheRealm(realm = "2.0.0")).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world plugin written for another SDK refuses the run`() {
        // Given
        val installed = theTaleOfTheRealm().dropLast(1) + world("realm", sdk = "^2")
        val expected = listOf(SdkNotMet(id("realm"), range("^2")))

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of world plugins only is refused for naming no rule system`() {
        // Given
        val installed = listOf(world("realm", requires = version1Of("ages")), world("ages"))
        val expected = listOf(NoSystem(id("realm")))

        // When
        val actual = runOf("realm", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of plugins naming several rule systems the first to name one is told, a world loaded before it not`() {
        // Given
        val installed = listOf(
            plugin("tale", system = "tiles@^1", requires = version1Of("book")),
            plugin("book", requires = version1Of("realm")),
            world("realm"),
        )
        val expected = listOf(SeveralSystems(id("book"), listOf(id("coins"), id("tiles"))))

        // When
        val actual = runOf("tale", installed).findings()

        // Then
        assertEquals(expected, actual)
    }
}
