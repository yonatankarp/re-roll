package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that goes to another creature than its caster (`notSelf` on a targeting of its own side), as Warding Bond.

private const val BLESSES = "resolution: { kind: automatic, effects: [{ kind: modifier, modifier: { kind: bonus, to: attacks, " +
    "amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 } }] }"

private fun aSpellAimedAt(targeting: String): SpellEntry =
    aSpellWith("level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: $targeting, $BLESSES }")

class SpellNotSelfReadTest {
    @Test
    fun `a spell of the caster's side written notSelf leaves the caster out`() {
        // Given
        val expected = true

        // When
        val actual = aSpellAimedAt("{ creatures: 1, range: touch, side: ally, notSelf: true }").spell?.notSelf

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one written without it may go to the caster`() {
        // Given
        val expected = false

        // When
        val actual = aSpellAimedAt("{ creatures: 1, range: touch, side: ally }").spell?.notSelf

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `notSelf on foes is told and the spell left out`() {
        // Given
        val expected = null to listOf(NotPlayedYet("activation.targeting.notSelf", "notSelf"))

        // When
        val read = aSpellAimedAt("{ creatures: 1, range: 60, side: enemy, notSelf: true }")
        val actual = read.spell to read.notPlayed.filter { it.piece == "notSelf" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped warding bond is written to go to another creature, and the key is read, not told`() {
        // Given
        val expected = Yaml.TrueOrFalse(true) to emptyList<NotPlayedYet>()
        val spells = readYaml(SRD52.resolve("spells/core.yaml").readText()).items.map { it.map }

        // When
        val written = spells.single { it["id"].text == "srd52:spell/warding-bond" }["activation"]["targeting"]["notSelf"]
        val actual = written to shipped<SpellEntry>("srd52:spell/warding-bond").notPlayed.filter { it.piece == "notSelf" }

        // Then
        assertEquals(expected, actual)
    }
}
