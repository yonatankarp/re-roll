package com.yonatankarp.reroll.kernel.selection

import kotlin.test.Test
import kotlin.test.assertEquals

// A run that is refused still says which plugins load and in what order, as a run that is chosen does: whoever tells
// of the refusal tells what else is wrong with those plugins.
class SelectionRefusedOrderTest {
    /**
     * The tale, for SDK ^2 like every plugin here, requires the zeta pack, the keep, a lost plugin that is not
     * installed, the able pack and the ring, which requires the tale back. The keep requires the able pack.
     */
    private fun aTaleNothingAccepts() = listOf(
        plugin("tale", sdk = "^2", requires = version1Of("zeta", "keep", "lost", "able", "ring")),
        plugin("keep", sdk = "^2", requires = version1Of("able")),
        plugin("zeta", sdk = "^2"),
        plugin("able", sdk = "^2"),
        plugin("ring", sdk = "^2", requires = version1Of("tale")),
    )

    @Test
    fun `a refused run names the plugins that load in the order they load`() {
        // Given
        val expected = listOf("able", "keep", "ring", "zeta", "tale")

        // When
        val actual = runOf("tale", aTaleNothingAccepts()).order.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    // No rule system the plugins name is installed, so none is looked at; the plugins still load.
    @Test
    fun `a run refused for its rule system names the plugins that load in the order they load`() {
        // Given
        val installed = listOf(
            plugin("tale", system = "cards@^1", requires = version1Of("zeta", "able")),
            plugin("zeta", system = "cards@^1"),
            plugin("able", system = "cards@^1"),
        )
        val expected = listOf("able", "zeta", "tale")

        // When
        val actual = runOf("tale", installed).order.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}
