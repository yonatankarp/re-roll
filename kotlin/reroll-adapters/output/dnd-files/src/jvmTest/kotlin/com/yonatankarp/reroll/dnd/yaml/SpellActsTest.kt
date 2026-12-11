package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a shipped spell's activation does something, whether the rules cast it or not.
class SpellActsTest {
    private fun acts(id: String): Boolean = shipped<SpellEntry>("srd52:spell/$id").acts

    @Test
    fun `a spell acts only where something it does plays`() {
        // Given
        val rows = mapOf(
            "a spell with no activation only tells" to ("arcane-lock" to false),
            "a spell dealing damage on a failed save acts" to ("burning-hands" to true),
            "a spell filling a place acts" to ("antilife-shell" to true),
            "a spell whose only effect is none the game counts only tells" to ("plane-shift" to false),
            "a spell blinding a creature that fails its save acts" to ("color-spray" to true),
            "a spell lifting a creature that fails its save only tells" to ("levitate" to false),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> acts(row.first) }

        // Then
        assertEquals(expected, actual)
    }
}
