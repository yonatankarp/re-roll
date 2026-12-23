package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// How a save goes otherwise for some creatures (`edges`), as Sleep's constructs, undead and elves: creatures of some
// types or peoples, or those immune to Exhaustion, that succeed without a roll against a failure that afflicts play, spared; an edge that only hampers
// the target is told and the spell plays without it; one that would play the spell stronger if left off is told and
// keeps the spell from playing.

/** A level 1 spell held for a minute, whose Wisdom save's failure leaves a foe Incapacitated, with the [edges] written. */
private fun anAfflictionWith(edges: String): SpellEntry = aSpellWith(
    "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 30, side: enemy }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: incapacitated, duration: { concentration: true, minutes: 1 }, repeatSave: true }], edges: [$edges] } }",
)

class SaveEdgesReadTest {
    @Test
    fun `creatures of types and peoples that succeed are spared the save`() {
        // Given
        val expected = Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Incapacitated), sparedTypes = setOf(CreatureType.Construct, CreatureType.Undead), sparedPeoples = setOf("elf"),
        )

        // When
        val actual = anAfflictionWith("{ creatureTypes: [elf, construct], roll: succeed }, { creatureTypes: [undead], roll: succeed }").spell
            ?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `creatures immune to exhaustion that succeed are spared the save`() {
        // Given
        val expected = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Incapacitated), sparesExhaustionImmune = true) to emptyList<NotPlayedYet>()

        // When
        val actual = anAfflictionWith("{ immuneTo: exhaustion, roll: succeed }").let { read -> read.spell?.let { seen(it).resolves[3] } to read.notPlayed.drop(2) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each edge the rules do not play is told and only one hampering the target lets the spell play`() {
        // Given
        val rows = mapOf(
            "a failure is told and plays" to ("{ creatureTypes: [plant], roll: fail }" to (listOf(NotPlayedYet("activation.resolution.edges.0.roll", "fail")) to true)),
            "disadvantage is told and plays" to ("{ creatureTypes: [construct], roll: disadvantage }" to (listOf(NotPlayedYet("activation.resolution.edges.0.roll", "disadvantage")) to true)),
            "advantage is told and does not play" to ("{ minSize: large, roll: advantage }" to (listOf(NotPlayedYet("activation.resolution.edges.0.roll", "advantage"), NotPlayedYet("activation.resolution.edges.0.minSize", "minSize")) to false)),
            "no save at all is told and does not play" to ("{ creatureTypes: [undead], roll: immune }" to (listOf(NotPlayedYet("activation.resolution.edges.0.roll", "immune")) to false)),
            "a success by size is told and does not play" to ("{ creatureTypes: [undead], minSize: large, roll: succeed }" to (listOf(NotPlayedYet("activation.resolution.edges.0.minSize", "minSize")) to false)),
            "a success for whoever its caster charmed is told and does not play" to ("{ charmedByCaster: true, roll: succeed }" to (listOf(NotPlayedYet("activation.resolution.edges.0.charmedByCaster", "charmedByCaster")) to false)),
            "a success for those immune to a condition is told and does not play" to ("{ immuneTo: charmed, roll: succeed }" to (listOf(NotPlayedYet("activation.resolution.edges.0.immuneTo", "charmed")) to false)),
            "a success for creatures named with an immunity besides is told and does not play" to ("{ creatureTypes: [undead], immuneTo: exhaustion, roll: succeed }" to (listOf(NotPlayedYet("activation.resolution.edges.0.immuneTo", "immuneTo")) to false)),
            "a success named by no creature is told whole and does not play" to ("{ roll: succeed }" to (listOf(NotPlayedYet("activation.resolution.edges.0", "edges")) to false)),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> anAfflictionWith(row.first).let { it.notPlayed.drop(2) to (it.spell != null) } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `creatures spared a damaging save are told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.edges", "edges")) to null

        // When
        val actual = aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 120, side: enemy }, resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d8 }, type: radiant }], edges: [{ creatureTypes: [undead], roll: succeed }] }")
            .let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
