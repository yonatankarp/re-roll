package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Every spell the SRD ships, its school and components aside: how many play as written, how many play with a piece told,
// and how many do not play. The first two only go up as the rules play more.
class SpellCensusTest {
    private data class Census(val playedWhole: Int, val playedInPart: Int, val notPlayed: Int)

    private val spells by lazy { shippedIds("spells").map { shipped<SpellEntry>(it.toString()) } }

    // What a spell tells beside its school and components, which every spell tells.
    private fun SpellEntry.toldBeyondItsWords(): List<NotPlayedYet> = notPlayed.filter { it.at != "school" && it.at != "components" }

    @Test
    fun `of the 339 shipped spells 30 play as written, 12 play with a piece told and 297 do not play`() {
        // Given
        val expected = Census(playedWhole = 30, playedInPart = 12, notPlayed = 297)

        // When
        val actual = Census(
            playedWhole = spells.count { it.spell != null && it.toldBeyondItsWords().isEmpty() },
            playedInPart = spells.count { it.spell != null && it.toldBeyondItsWords().isNotEmpty() },
            notPlayed = spells.count { it.spell == null },
        )

        // Then
        assertEquals(expected, actual)
    }
}
