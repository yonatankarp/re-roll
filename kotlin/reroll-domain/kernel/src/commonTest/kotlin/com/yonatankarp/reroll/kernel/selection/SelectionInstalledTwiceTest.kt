package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.InstalledTwice
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SystemNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.UnknownSystem
import kotlin.test.Test
import kotlin.test.assertEquals

// Plugins are installed in several places and met in one order. Of two with one id the first is the one that loads,
// and each later copy stops a run that needs that plugin, and no other run.
class SelectionInstalledTwiceTest {
    @Test
    fun `a plugin installed twice cannot be run`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("bestiary"))
        val expected = listOf(InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed three times is found twice`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("bestiary"), plugin("bestiary"))
        val expected = listOf(InstalledTwice(id("bestiary")), InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("bestiary", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed twice does not stop a run that leaves it out`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("expansion"), plugin("expansion"))
        val expected = listOf("bestiary")

        // When
        val actual = runOf("bestiary", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary, which is met twice: before the mill and after it, around another plugin, and
    // with its second copy last of all.
    @Test
    fun `a required plugin installed twice is found wherever its second copy is met`() {
        // Given
        val mill = plugin("the-mill", requires = version1Of("bestiary"))
        val bestiary = plugin("bestiary")
        val met = mapOf(
            "first of all" to listOf(bestiary, mill, bestiary),
            "between two others" to listOf(mill, bestiary, plugin("armoury"), bestiary, plugin("homebrew")),
            "last" to listOf(mill, bestiary, plugin("armoury"), bestiary),
        )
        val expected = met.mapValues { listOf(InstalledTwice(id("bestiary"))) }

        // When
        val actual = met.mapValues { (_, installed) -> runOf("the-mill", installed).findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed twice two levels down stops the run`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("expansion")),
            plugin("expansion", requires = version1Of("bestiary")),
            plugin("bestiary"),
            plugin("bestiary"),
        )
        val expected = listOf(InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill requires the bestiary as ^2. The copy met second is 2.0.0, and the first is the one held to it.
    @Test
    fun `the first copy met is the one whose version is held to a range`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = listOf("bestiary" to "^2")),
            plugin("bestiary", version = "1.0.0"),
            plugin("bestiary", version = "2.0.0"),
        )
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")),
            InstalledTwice(id("bestiary")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The second bestiary is for another SDK and another rule system and requires a plugin that is not installed.
    @Test
    fun `what a second copy says of itself is not read`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary")),
            plugin("bestiary"),
            plugin("bestiary", sdk = "^2", system = "tiles@^1", requires = version1Of("wilderness")),
        )
        val expected = listOf(InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the first copy requires is followed`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary")),
            plugin("bestiary", requires = version1Of("wilderness")),
            plugin("bestiary"),
        )
        val expected = listOf(Missing(id("bestiary"), id("wilderness")), InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The bestiary loads before the expansion, and the expansion's second copy is met before the bestiary's.
    @Test
    fun `plugins installed twice are found in the order their later copies are met`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary", "expansion")),
            plugin("bestiary"),
            plugin("expansion"),
            plugin("expansion"),
            plugin("bestiary"),
        )
        val expected = listOf(InstalledTwice(id("expansion")), InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The homebrew, the expansion and the bestiary are each installed twice. The mill does not require the
    // expansion.
    @Test
    fun `of several plugins installed twice only those of the run are found`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary", "homebrew")),
            plugin("bestiary"),
            plugin("expansion"),
            plugin("homebrew"),
            plugin("homebrew"),
            plugin("expansion"),
            plugin("bestiary"),
        )
        val expected = listOf(InstalledTwice(id("homebrew")), InstalledTwice(id("bestiary")))

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed twice and another three times are found copy by copy as met`() {
        // Given
        val mill = plugin("the-mill", requires = version1Of("bestiary"))
        val installed = listOf(mill, plugin("bestiary"), mill, plugin("bestiary"), plugin("bestiary"))
        val expected = listOf(
            InstalledTwice(id("the-mill")),
            InstalledTwice(id("bestiary")),
            InstalledTwice(id("bestiary")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The mill, for SDK ^2 and coins ^2, requires a bestiary newer than the one installed and a wilderness that
    // is not installed. The bestiary requires the mill, and both are installed twice.
    @Test
    fun `second copies are found after what following the requirements meets and before the sdk`() {
        // Given
        val installed = listOf(
            plugin(
                "the-mill",
                sdk = "^2",
                system = "coins@^2",
                requires = listOf("bestiary" to "^2", "wilderness" to "^1"),
            ),
            plugin("bestiary", requires = version1Of("the-mill")),
            plugin("bestiary"),
            plugin("the-mill"),
        )
        val expected = listOf(
            RequirementNotMet(id("the-mill"), id("bestiary"), range("^2"), version("1.0.0")),
            Cycle(id("the-mill"), id("bestiary")),
            Missing(id("the-mill"), id("wilderness")),
            InstalledTwice(id("bestiary")),
            InstalledTwice(id("the-mill")),
            SdkNotMet(id("the-mill"), range("^2")),
            SystemNotMet(id("the-mill"), id("coins"), range("^2"), version("1.0.0")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The first bestiary is written for tiles, the mill for coins.
    @Test
    fun `the rule system is still looked for when a plugin is installed twice`() {
        // Given
        val installed = listOf(
            plugin("the-mill", requires = version1Of("bestiary")),
            plugin("bestiary", system = "tiles@^1"),
            plugin("bestiary"),
        )
        val expected = listOf(
            InstalledTwice(id("bestiary")),
            SeveralSystems(id("bestiary"), listOf(id("coins"), id("tiles"))),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule system that is not installed is found after a plugin installed twice`() {
        // Given
        val mill = plugin("the-mill", requires = version1Of("bestiary"))
        val installed = listOf(mill, plugin("bestiary"), plugin("bestiary"))
        val expected = listOf(
            InstalledTwice(id("bestiary")),
            UnknownSystem(id("bestiary"), id("coins")),
            UnknownSystem(id("the-mill"), id("coins")),
        )

        // When
        val actual = runOf("the-mill", installed, systems = emptyList()).findings()

        // Then
        assertEquals(expected, actual)
    }
}
