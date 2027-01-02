package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped spell that does nothing the rules play in a fight is read with no spell, and what it does is told.
class SpellsNotPlayedTest {
    @Test
    fun `what each shipped spell does that the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "guidance's bonus to checks is told" to ("srd52:spell/guidance" to (listOf(NotPlayedYet("activation.resolution.effects.0.modifier.to", "checks"), NotPlayedYet("activation.resolution.effects.0.pick", "pick")) to null)),
            "wall of ice's ring and its wall are told" to (
                "srd52:spell/wall-of-ice" to (
                    listOf(
                        NotPlayedYet("activation.targeting.area.shape", "ring"),
                        NotPlayedYet("activation.resolution.onFail.0", "zone"),
                        NotPlayedYet("upcast.perSlotLevel", "addDice"),
                    ) to null
                    )
                ),
            "counterspell's trigger and what it does are told" to ("srd52:spell/counterspell" to (listOf(NotPlayedYet("activation.trigger.spellCast", "spellCast"), NotPlayedYet("activation.resolution.onFail.0", "counter")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> shipped<SpellEntry>(row.first).let { it.notPlayed to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a spell that takes longer than a turn to cast is not told for it, and plays no spell while its ordeal is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.1", "ordeal")) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/resurrection")
            .let { entry -> entry.notPlayed.filter { it.at == "outOfCombat" || it.piece == "ordeal" } to entry.spell }

        // Then
        assertEquals(expected, actual)
    }
}
