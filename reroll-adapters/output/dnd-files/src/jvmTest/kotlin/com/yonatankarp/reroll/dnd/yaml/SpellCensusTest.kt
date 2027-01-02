package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Every spell the SRD ships: how many play as written, how many play with a piece told,
// and how many do not play. The first two only go up as the rules play more, or down where the data is put right.
class SpellCensusTest {
    private data class Census(val playedWhole: Int, val playedInPart: Int, val notPlayed: Int)

    private val spells by lazy { shippedIds("spells").map { shipped<SpellEntry>(it.toString()) } }

    @Test
    fun `of the 339 shipped spells 42 play as written, 14 play with a piece told and 283 do not play`() {
        // Given: Mass Cure Wounds heals up to six creatures in a 30-foot Sphere, as the SRD prints, which is told
        val expected = Census(playedWhole = 42, playedInPart = 14, notPlayed = 283)

        // When
        val actual = Census(
            playedWhole = spells.count { it.spell != null && it.notPlayed.isEmpty() },
            playedInPart = spells.count { it.spell != null && it.notPlayed.isNotEmpty() },
            notPlayed = spells.count { it.spell == null },
        )

        // Then
        assertEquals(expected, actual)
    }
}
