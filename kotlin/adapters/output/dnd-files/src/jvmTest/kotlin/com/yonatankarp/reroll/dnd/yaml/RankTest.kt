package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where entries of two books share a name, the books rank as the rules rank them.
class RankTest {
    @Test
    fun `the player's handbook monster manual and guide rank first, any other book next and the srd last`() {
        // Given
        val books = listOf("phb", "monster-manual", "dmg", "xge", "srd52")
        val expected = listOf(0, 1, 2, 3, 4)

        // When
        val actual = books.map { DndFiles.rank(PluginId.of(it)) }

        // Then
        assertEquals(expected, actual)
    }
}
