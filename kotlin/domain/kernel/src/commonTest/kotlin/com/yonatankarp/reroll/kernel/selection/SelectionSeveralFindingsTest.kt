package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SystemNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.UnknownSystem
import kotlin.test.Test
import kotlin.test.assertEquals

// Everything in the way of a run is found at once, in the order it is looked for: what following the requirements
// meets, then the SDK plugin by plugin, then the rule system.
class SelectionSeveralFindingsTest {
    /**
     * The mill, for SDK ^2, requires a wilderness that is not installed, an expansion newer than the one installed,
     * and the bestiary, which requires the mill. The expansion is for SDK ^3.
     */
    private fun aMillWithEverythingWrong(mill: String = "coins@^1", bestiary: String, expansion: String) = listOf(
        plugin(
            "the-mill",
            sdk = "^2",
            system = mill,
            requires = listOf("wilderness" to "^1", "expansion" to "^2", "bestiary" to "^1"),
        ),
        plugin("bestiary", system = bestiary, requires = version1Of("the-mill")),
        plugin("expansion", sdk = "^3", system = expansion),
    )

    private val beforeTheSystem = listOf(
        Cycle(id("the-mill"), id("bestiary")),
        RequirementNotMet(id("the-mill"), id("expansion"), range("^2"), version("1.0.0")),
        Missing(id("the-mill"), id("wilderness")),
        SdkNotMet(id("expansion"), range("^3")),
        SdkNotMet(id("the-mill"), range("^2")),
    )

    @Test
    fun `the rule system is still looked for when a required plugin is missing`() {
        // Given
        val installed = listOf(plugin("the-mill", requires = version1Of("bestiary")))
        val expected = listOf(Missing(id("the-mill"), id("bestiary")), UnknownSystem(id("the-mill"), id("coins")))

        // When
        val actual = runOf("the-mill", installed, systems = emptyList()).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version an sdk and a rule system not accepted are found in that order`() {
        // Given
        val installed = listOf(
            plugin("the-mill", sdk = "^2", requires = listOf("bestiary" to "^2")),
            plugin("bestiary", system = "coins@^3"),
        )
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")),
            SdkNotMet(id("the-mill"), range("^2")),
            SystemNotMet(id("bestiary"), id("coins"), range("^3"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of every finding with a rule system too old`() {
        // Given
        val installed = aMillWithEverythingWrong(bestiary = "coins@^1.1", expansion = "coins@^2")
        val expected = beforeTheSystem + listOf(
            SystemNotMet(id("bestiary"), id("coins"), range("^1.1"), version("1.0.0")),
            SystemNotMet(id("expansion"), id("coins"), range("^2"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of every finding with two rule systems named`() {
        // Given
        val installed = aMillWithEverythingWrong(bestiary = "tiles@^1.1", expansion = "coins@^2")
        val expected = beforeTheSystem + SeveralSystems(id("bestiary"), listOf(id("coins"), id("tiles")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one of every finding with a rule system that is not installed`() {
        // Given
        val installed = aMillWithEverythingWrong(mill = "runes@^1", bestiary = "runes@^1", expansion = "runes@^1")
        val expected = beforeTheSystem + listOf(
            UnknownSystem(id("bestiary"), id("runes")),
            UnknownSystem(id("expansion"), id("runes")),
            UnknownSystem(id("the-mill"), id("runes")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }
}
