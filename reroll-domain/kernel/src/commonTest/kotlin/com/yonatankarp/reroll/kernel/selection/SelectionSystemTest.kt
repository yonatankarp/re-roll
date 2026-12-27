package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SystemNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.UnknownSystem
import kotlin.test.Test
import kotlin.test.assertEquals

// The plugins of a run all name one rule system, which must be installed in a version each of them accepts. The
// rule systems here are coins, tiles, cards and runes.
class SelectionSystemTest {
    /** The mill on the expansion on the bestiary, each written for the rule system given. */
    private fun theMillOnExpandedRules(
        mill: String = "coins@^1",
        expansion: String = "coins@^1",
        bestiary: String = "coins@^1",
    ) = listOf(
        plugin("the-mill", system = mill, requires = version1Of("expansion")),
        plugin("expansion", system = expansion, requires = version1Of("bestiary")),
        plugin("bestiary", system = bestiary),
    )

    @Test
    fun `a run plays on the installed rule system its plugins name`() {
        // Given
        val systems = listOf(system("tiles", "3.0.0"), system("coins", "1.4.2"), system("cards", "1.0.0"))
        val expected = "coins 1.4.2"

        // When
        val actual = runOf("bestiary", listOf(plugin("bestiary")), systems).ruleSystem()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two installed rule systems with one id the first is the one a run plays on`() {
        // Given
        val installed = listOf(plugin("bestiary", system = "coins@^2"))
        val systems = listOf(system("coins", "2.5.0"), system("coins", "1.0.0"))
        val expected = "coins 2.5.0"

        // When
        val actual = runOf("bestiary", installed, systems).ruleSystem()

        // Then
        assertEquals(expected, actual)
    }

    // The second coins would do. Nobody looks past the first.
    @Test
    fun `the first of two rule systems with one id is the one held to the range`() {
        // Given
        val installed = listOf(plugin("bestiary", system = "coins@^2"))
        val systems = listOf(system("coins", "1.0.0"), system("coins", "2.5.0"))
        val expected = listOf(SystemNotMet(id("bestiary"), id("coins"), range("^2"), version("1.0.0")))

        // When
        val actual = runOf("bestiary", installed, systems).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin written for a rule system that is not installed is refused`() {
        // Given
        val systems = listOf(system("tiles", "1.0.0"))
        val expected = listOf(UnknownSystem(id("bestiary"), id("coins")))

        // When
        val actual = runOf("bestiary", listOf(plugin("bestiary")), systems).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that is not installed is found for each plugin in the order they load`() {
        // Given
        val installed = theMillOnExpandedRules(mill = "runes@^1", expansion = "runes@^1", bestiary = "runes@^1")
        val systems = listOf(system("coins", "1.0.0"), system("tiles", "1.0.0"))
        val expected = listOf(
            UnknownSystem(id("bestiary"), id("runes")),
            UnknownSystem(id("expansion"), id("runes")),
            UnknownSystem(id("the-mill"), id("runes")),
        )

        // When
        val actual = runOf("the-mill", installed, systems).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The bestiary is written for coins in each range, with coins installed in the version beside it.
    @Test
    fun `a rule system is refused in a version outside the range and taken in one inside it`() {
        // Given
        val refused = listOf("^2" to "1.0.0", "^1" to "2.0.0", "^1.5" to "1.4.9")
        val taken = listOf("^1.5" to "1.12.0")
        val expected =
            refused.associateWith { (range, found) ->
                listOf(SystemNotMet(id("bestiary"), id("coins"), range(range), version(found)))
            } + taken.associateWith { emptyList() }

        // When
        val actual = (refused + taken).associateWith { (range, found) ->
            val installed = listOf(plugin("bestiary", system = "coins@$range"))
            runOf("bestiary", installed, listOf(system("coins", found))).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    // Coins 1.0.0 is installed, and one of the three plugins needs a later one.
    @Test
    fun `a rule system too old for one plugin is found whichever of the run it is`() {
        // Given
        val runs = mapOf(
            "bestiary" to theMillOnExpandedRules(bestiary = "coins@^1.1"),
            "expansion" to theMillOnExpandedRules(expansion = "coins@^1.1"),
            "the-mill" to theMillOnExpandedRules(mill = "coins@^1.1"),
        )
        val expected = runs.mapValues { (plugin, _) ->
            listOf(SystemNotMet(id(plugin), id("coins"), range("^1.1"), version("1.0.0")))
        }

        // When
        val actual = runs.mapValues { (_, installed) -> runOf("the-mill", installed).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system too old is found for each plugin in the order they load`() {
        // Given
        val installed = theMillOnExpandedRules(mill = "coins@^1.3", expansion = "coins@^1.2", bestiary = "coins@^1.1")
        val expected = listOf(
            SystemNotMet(id("bestiary"), id("coins"), range("^1.1"), version("1.0.0")),
            SystemNotMet(id("expansion"), id("coins"), range("^1.2"), version("1.0.0")),
            SystemNotMet(id("the-mill"), id("coins"), range("^1.3"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion is written for tiles and the others for coins. Whether either is installed is not asked.
    @Test
    fun `a run whose plugins name two rule systems is refused under the plugin that loads first`() {
        // Given
        val installed = theMillOnExpandedRules(expansion = "tiles@^1")
        val systems = mapOf(
            "both installed" to listOf(system("coins", "1.0.0"), system("tiles", "1.0.0")),
            "neither installed" to emptyList(),
        )
        val expected = systems.mapValues { listOf(SeveralSystems(id("bestiary"), listOf(id("coins"), id("tiles")))) }

        // When
        val actual = systems.mapValues { (_, there) -> runOf("the-mill", installed, there).findings() }

        // Then
        assertEquals(expected, actual)
    }

    // They load bestiary, expansion, mill, and so name tiles, coins, cards.
    @Test
    fun `the rule systems a run names are listed in order of their ids`() {
        // Given
        val installed = theMillOnExpandedRules(mill = "cards@^1", expansion = "coins@^1", bestiary = "tiles@^1")
        val expected = listOf(SeveralSystems(id("bestiary"), listOf(id("cards"), id("coins"), id("tiles"))))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // Tiles is named by two plugins, and the coins installed is too old for the expansion.
    @Test
    fun `a rule system named twice is listed once and no version is held when a run names two`() {
        // Given
        val installed = theMillOnExpandedRules(mill = "tiles@^1", expansion = "coins@^2", bestiary = "tiles@^1")
        val systems = listOf(system("coins", "1.0.0"), system("tiles", "1.0.0"))
        val expected = listOf(SeveralSystems(id("bestiary"), listOf(id("coins"), id("tiles"))))

        // When
        val actual = runOf("the-mill", installed, systems).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule system of a plugin left out of the run does not matter`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary")),
            plugin("bestiary"),
            plugin("expansion", system = "tiles@^1"),
        )
        val expected = listOf("bestiary", "the-mill")

        // When
        val actual = runOf("the-mill", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }
}
