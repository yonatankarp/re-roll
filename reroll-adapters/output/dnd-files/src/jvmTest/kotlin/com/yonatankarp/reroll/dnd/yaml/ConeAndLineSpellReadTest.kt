package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell whose area is a cone or a line from its caster plays catching every creature in it, its length its `radius`
// and a line 5 feet wide where no `width` is written. Any other way of writing one is told.

private const val A_SAVE =
    "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 3d6 }, type: fire }], onSuccessDamage: half }"

private fun aSpellFilling(area: String, more: String = ""): SpellEntry = aSpellWith(
    "level: 1, duration: instantaneous, activation: { cost: [action, slot], targeting: { area: { $area }, range: self, side: enemy$more }, $A_SAVE }",
)

private fun told(at: String, piece: String) = listOf(NotPlayedYet("activation.targeting.$at", piece))

class ConeAndLineSpellReadTest {
    @Test
    fun `a cone or a line from its caster is read with its size, and reaches as far as it is long`() {
        // Given
        val rows = mapOf(
            "a cone" to ("shape: cone, radius: 60" to (Spell.Resolution.Save.Cone(60) to 60)),
            "a line with no width written" to ("shape: line, radius: 100" to (Spell.Resolution.Save.Line(100, 5) to 100)),
            "a line 10 feet wide" to ("shape: line, radius: 60, width: 10" to (Spell.Resolution.Save.Line(60, 10) to 60)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row ->
            aSpellFilling(row.first).spell?.let { spell -> (spell.resolves as? Spell.Resolution.Save)?.area to spell.range }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of a cone or a line the rules do not play is told at its place, and no spell plays`() {
        // Given
        val rows = mapOf(
            "a cone of the caster's choice" to (aSpellFilling("shape: cone, radius: 15", ", choice: true") to listOf(NotPlayedYet("activation.targeting", "area"))),
            "a line for those the caster sees" to (aSpellFilling("shape: line, radius: 30", ", seen: true") to told("seen", "seen")),
            "a cone for some kinds of creature" to (
                aSpellFilling("shape: cone, radius: 15", ", creatureTypes: [undead]") to told("creatureTypes", "creatureTypes")
                ),
            "a cone of no whole squares" to (aSpellFilling("shape: cone, radius: 12") to told("area.radius", "radius")),
            "a line of no whole squares" to (aSpellFilling("shape: line, radius: 32") to told("area.radius", "radius")),
            "a line a part of a square wide" to (aSpellFilling("shape: line, radius: 30, width: 3") to told("area.width", "width")),
            "a cone with a width" to (aSpellFilling("shape: cone, radius: 15, width: 5") to told("area.width", "width")),
        )
        val expected = rows.mapValues { (_, row) -> row.second to null }

        // When
        val actual = rows.mapValues { (_, row) -> row.first.let { it.notPlayed to it.spell } }

        // Then
        assertEquals(expected, actual)
    }
}
