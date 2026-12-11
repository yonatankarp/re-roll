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
            "light's zone is told" to ("srd52:spell/light" to (listOf(NotPlayedYet("activation.resolution.effects.0", "zone")) to null)),
            "spare the dying's stabilising is told" to ("srd52:spell/spare-the-dying" to (listOf(NotPlayedYet("activation.resolution.effects.0", "stabilize")) to null)),
            "fireball's area that catches every side and its half damage on a success are told" to ("srd52:spell/fireball" to (listOf(
                NotPlayedYet("activation.targeting", "area"),
                NotPlayedYet("activation.resolution.onSuccessDamage", "half"),
                NotPlayedYet("upcast.perSlotLevel", "addDice"),
            ) to null)),
            "counterspell's trigger and what it does are told" to ("srd52:spell/counterspell" to (listOf(NotPlayedYet("activation.trigger.spellCast", "spellCast"), NotPlayedYet("activation.resolution.onFail.0", "counter")) to null)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> shipped<SpellEntry>(row.first).let { it.notPlayed.drop(2) to it.spell } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell that takes longer than a turn to cast is told why`() {
        // Given
        val expected = NotPlayedYet("outOfCombat", "castingTime") to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/resurrection").let { it.notPlayed.last() to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
