package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Tasha's puzzles and sidekick classes are read by the Dungeon Master, not played, so their folders are left out of a
// run and told as not played, never refused as unknown.
class UnplayedFoldersTest {
    @Test
    fun `puzzles and sidekick classes are folders of kinds not played`() {
        // Given
        val expected = setOf("puzzles", "sidekick-classes")

        // When
        val actual = expected.filter { it in UNPLAYED_KINDS.keys }.toSet()

        // Then
        assertEquals(expected, actual)
    }
}
