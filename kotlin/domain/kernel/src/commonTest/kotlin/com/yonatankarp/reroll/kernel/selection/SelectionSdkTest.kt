package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import kotlin.test.Test
import kotlin.test.assertEquals

// Every plugin of a run must be written for the SDK there is, 1.0.0.
class SelectionSdkTest {
    @Test
    fun `a plugin written for an sdk range that leaves this sdk out is refused`() {
        // Given
        val refused = listOf("^2", "^0.9", "^1.1", "^1.0.1")
        val taken = listOf("^1.0.0", "^1.0")
        val expected =
            refused.associateWith { listOf(SdkNotMet(id("bestiary"), range(it))) } + taken.associateWith { emptyList() }

        // When
        val actual = (refused + taken).associateWith { sdk ->
            runOf("bestiary", listOf(plugin("bestiary", sdk = sdk))).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    // The mill on the expansion on the bestiary, and one of the three is written for another SDK.
    @Test
    fun `a plugin for another sdk is found whichever of the run it is`() {
        // Given
        val plugins = listOf("bestiary", "expansion", "the-mill")
        val expected = plugins.associateWith { listOf(SdkNotMet(id(it), range("^2"))) }

        // When
        val actual = plugins.associateWith { other ->
            fun sdkOf(plugin: String) = if (plugin == other) "^2" else "^1"
            val installed = listOf(
                plugin("the-mill", sdk = sdkOf("the-mill"), requires = version1Of("expansion")),
                plugin("expansion", sdk = sdkOf("expansion"), requires = version1Of("bestiary")),
                plugin("bestiary", sdk = sdkOf("bestiary")),
            )
            runOf("the-mill", installed).findings()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plugins for another sdk are found in the order they load`() {
        // Given
        val installed = listOf(
            plugin("the-mill", sdk = "^4", requires = version1Of("expansion")),
            plugin("expansion", sdk = "^3", requires = version1Of("bestiary")),
            plugin("bestiary", sdk = "^2"),
        )
        val expected = listOf(
            SdkNotMet(id("bestiary"), range("^2")),
            SdkNotMet(id("expansion"), range("^3")),
            SdkNotMet(id("the-mill"), range("^4")),
        )

        // When
        val actual = runOf("the-mill", installed).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sdk of a plugin left out of the run does not matter`() {
        // Given
        val installed = listOf(plugin("bestiary"), plugin("expansion", sdk = "^2", requires = version1Of("bestiary")))
        val expected = listOf("bestiary")

        // When
        val actual = runOf("bestiary", installed).loaded()

        // Then
        assertEquals(expected, actual)
    }
}
