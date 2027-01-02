package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that outlines a creature, as Faerie Fire's: Advantage for attacks against it, no benefit from being
// Invisible and the Dim Light it sheds, all three while its caster concentrates, on every creature in a cube round a
// point. Any of them without the others, or read otherwise, is told and the spell does not play.

private const val A_MINUTE_HELD = "{ concentration: true, minutes: 1 }"

private fun modifying(modifier: String, lasts: String = A_MINUTE_HELD) = "{ kind: modifier, modifier: $modifier, duration: $lasts }"

private val OPENS = modifying("{ kind: advantage, on: attacksAgainst }")
private val SHOWS = modifying("{ kind: outlined }")
private val SHEDS = modifying("{ kind: sheds, light: dim, feet: 10 }")

/** A level 1 spell held a minute whose Dexterity save, made in [area], fails as [onFail] says. */
private fun anOutliningSpell(vararg onFail: String, area: String = "{ area: { shape: cube, radius: 20 }, range: 60, side: enemy }") = aSpellWith(
    "level: 1, duration: $A_MINUTE_HELD, activation: { cost: [action, slot], targeting: $area, " +
        "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, onFail: [${onFail.joinToString()}] } }",
)

private fun told(at: String, piece: String) = listOf(NotPlayedYet("activation.$at", piece)) to null

class OutlineReadTest {
    @Test
    fun `the three pieces together outline every creature in a cube round a point`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to
            (Spell.Resolution.Save.OnFail.Outlines(Glow.Shining(0, 10)) to Spell.Resolution.Save.PlacedCube(20))

        // When
        val actual = anOutliningSpell(OPENS, SHOWS, SHEDS).let { read ->
            read.notPlayed to (read.spell?.resolves as? Spell.Resolution.Save)?.let { it.onFail to it.area }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an outline the rules do not play whole is told and the spell does not play`() {
        // Given
        val rows = mapOf(
            "with no light" to (anOutliningSpell(OPENS, SHOWS) to told("resolution.onFail", "onFail")),
            "with no advantage" to (anOutliningSpell(SHOWS, SHEDS) to told("resolution.onFail", "onFail")),
            "leaving the creature its invisibility" to (anOutliningSpell(OPENS, SHEDS) to told("resolution.onFail", "onFail")),
            "with its light twice" to (anOutliningSpell(OPENS, SHOWS, SHEDS, SHEDS) to told("resolution.onFail", "onFail")),
            "beside a condition" to (
                anOutliningSpell(OPENS, SHOWS, SHEDS, "{ kind: applyCondition, condition: paralyzed, duration: $A_MINUTE_HELD, repeatSave: true }") to
                    told("resolution.onFail", "onFail")
                ),
            "shedding bright light" to (
                anOutliningSpell(OPENS, SHOWS, modifying("{ kind: sheds, light: bright, feet: 10 }")) to
                    told("resolution.onFail.2.modifier.light", "bright")
                ),
            "giving the creature advantage on its own attacks" to (
                anOutliningSpell(modifying("{ kind: advantage, on: attacks }"), SHOWS, SHEDS) to
                    told("resolution.onFail.0.modifier.on", "attacks")
                ),
            "giving advantage once" to (
                anOutliningSpell(modifying("{ kind: advantage, on: attacksAgainst, once: true }"), SHOWS, SHEDS) to
                    told("resolution.onFail.0.modifier.once", "once")
                ),
            "for a minute whatever its caster does" to (
                anOutliningSpell(OPENS, modifying("{ kind: outlined }", "{ minutes: 1 }"), SHEDS) to
                    told("resolution.onFail.1.duration", "duration")
                ),
            "on one foe" to (
                anOutliningSpell(OPENS, SHOWS, SHEDS, area = "{ creatures: 1, range: 60, side: enemy }") to told("targeting", "targeting")
                ),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> row.first.notPlayed to row.first.spell }

        // Then
        assertEquals(expected, actual)
    }
}
