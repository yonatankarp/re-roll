package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A save at one foe whose failure also returns it to its true form (`revertShape`), as Moonbeam's does; Moonbeam
// itself leaves a zone beside it and moves its area, which wait on lane Z2, so it stays told.

/** A Constitution save at one foe against 2d10 Radiant, halved on a success, leaving [onFail] on a failure. */
private fun aBeam(onFail: String) = aSpellCast(
    "cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: con, " +
        "dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d10 }, type: radiant }], onSuccessDamage: half, " +
        "onFail: [$onFail] }",
)

class RevertShapeReadTest {
    @Test
    fun `returning to its true form on a failure plays`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to Rider.RevertsShape

        // When
        val actual = aBeam("{ kind: revertShape }").let { entry ->
            entry.notPlayed to ((entry.spell?.resolves as? Spell.Resolution.Save)?.onFail as? Spell.Resolution.Save.OnFail.Damages)?.rider
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped moonbeam's return to true form is read, and the spell, whose zone and moving area are told, does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.1", "zone")) to false

        // When
        val actual = shipped<SpellEntry>("srd52:spell/moonbeam").let { entry ->
            entry.notPlayed.filter { it.at.startsWith("activation.resolution.onFail") } to (entry.spell != null)
        }

        // Then
        assertEquals(expected, actual)
    }
}
