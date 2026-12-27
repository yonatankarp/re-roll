package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Lesser Restoration ends one condition and no disease (SRD 5.2.1, 07-spells.txt), so the shipped spell writes no
// disease for the reader to tell. (The Solar's casting of it is left out before its cure is read, so it tells nothing.)
class LesserRestorationReadTest {
    @Test
    fun `the shipped lesser restoration tells no disease`() {
        // Given
        val expected = emptyList<NotPlayedPiece>()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/lesser-restoration").notPlayed.filter { it.piece == "disease" }.map { NotPlayedPiece(it.at) }

        // Then
        assertEquals(expected, actual)
    }

    private data class NotPlayedPiece(val at: String)
}
