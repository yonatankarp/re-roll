package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import kotlin.test.Test
import kotlin.test.assertEquals

// A required plugin must be installed in a version the range written for it accepts.
class SelectionVersionTest {
    // The mill requires the bestiary in each range, with the bestiary installed in the version beside it.
    @Test
    fun `a required plugin is refused in a version outside the range and taken in one inside it`() {
        // Given
        val refused =
            listOf("^2" to "1.0.0", "^1" to "2.0.0", "^1.3" to "1.2.9", "^1.2.4" to "1.2.3", "^0.1" to "0.2.0")
        val taken = listOf("^1.2" to "1.10.0", "^1.2.3" to "1.2.3")
        val expected =
            refused.associateWith { (range, found) ->
                listOf(RequirementNotMet(id("the-mill"), id("bestiary"), range(range), version(found)))
            } + taken.associateWith { emptyList() }

        // When
        val actual = (refused + taken).associateWith { (range, found) ->
            val mill = plugin("the-mill", requires = listOf("bestiary" to range))
            val installed = listOf(mill, plugin("bestiary", version = found))
            runOf("the-mill", installed).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary, the expansion and the homebrew, all installed as 1.0.0, one of them as ^2.
    @Test
    fun `a version not accepted is found whichever of three requirements it is`() {
        // Given
        val required = listOf("bestiary", "expansion", "homebrew")
        val expected = required.associateWith {
            listOf(RequirementNotMet(id("the-mill"), id(it), range("^2"), version("1.0.0")))
        }

        // When
        val actual = required.associateWith { tooOld ->
            val mill = plugin("the-mill", requires = required.map { it to if (it == tooOld) "^2" else "^1" })
            runOf("the-mill", required.map { plugin(it) } + mill).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `versions not accepted are found in order of the required ids however the plugin lists them`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = listOf("homebrew" to "^4", "expansion" to "^3", "bestiary" to "^2")),
            plugin("bestiary"),
            plugin("expansion"),
            plugin("homebrew"),
        )
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")),
            RequirementNotMet(id("the-mill"), id("expansion"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("the-mill"), id("homebrew"), range("^4"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin required twice is held to each range`() {
        // Given
        val mill = plugin("the-mill", requires = listOf("bestiary" to "^2", "bestiary" to "^1"))
        val installed = listOf(mill, plugin("bestiary"))
        val expected = listOf(RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two ranges for one plugin are held in the order the plugin lists them`() {
        // Given
        val mill = plugin("the-mill", requires = listOf("bestiary" to "^3", "bestiary" to "^2"))
        val installed = listOf(mill, plugin("bestiary"))
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the expansion and the wilderness as ^2, and the expansion the wilderness as ^3. The
    // expansion's requirements are followed before the mill's next one.
    @Test
    fun `a version two plugins do not accept is found for the deeper one first`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = listOf("expansion" to "^1", "wilderness" to "^2")),
            plugin("expansion", requires = listOf("wilderness" to "^3")),
            plugin("wilderness"),
        )
        val expected = listOf(
            RequirementNotMet(id("expansion"), id("wilderness"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("the-mill"), id("wilderness"), range("^2"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that is not installed is missing and has no version to refuse`() {
        // Given
        val installed = listOf(plugin("the-mill", requires = listOf("bestiary" to "^2")))
        val expected = listOf(Missing(id("the-mill"), id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the version of a required plugin is held before what that plugin requires is followed`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = listOf("expansion" to "^2")),
            plugin("expansion", requires = version1Of("bestiary")),
        )
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("expansion"), range("^2"), version("1.0.0")),
            Missing(id("expansion"), id("bestiary")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin that requires itself is held to its own version before the ring is found`() {
        // Given
        val installed = listOf(plugin("bestiary", requires = listOf("bestiary" to "^2")))
        val expected = listOf(
            RequirementNotMet(id("bestiary"), id("bestiary"), range("^2"), version("1.0.0")),
            Cycle(id("bestiary"), id("bestiary")),
        )

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion is installed and requires a bestiary the installed one is not. A run of the bestiary alone
    // does not load it.
    @Test
    fun `what a plugin left out of the run requires is not held to anything`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("expansion", requires = listOf("bestiary" to "^2")))
        val expected = listOf("bestiary")

        // When
        val actual = runOf("bestiary", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }
}
