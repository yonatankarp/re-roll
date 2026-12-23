package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that strikes only creatures of some types (`creatureTypes`), as Hold Person's Humanoid, plays where it picks
// creatures of a side: it strikes those types alone. In an area the types are still told; a type the rules don't know,
// or none, refuses the content.

/** A level 1 spell held for a minute whose Wisdom save's failure paralyzes, aimed by [targeting]. */
private fun aHoldAimedBy(targeting: String): SpellEntry = aSpellWith(
    "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { $targeting }, resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: paralyzed, duration: { concentration: true, minutes: 1 }, repeatSave: true }] } }",
)

class CreatureTypeTargetingReadTest {
    @Test
    fun `a spell at creatures of some types strikes those types alone`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to setOf(CreatureType.Humanoid, CreatureType.Beast)

        // When
        val actual = aHoldAimedBy("creatures: 1, range: 60, side: enemy, creatureTypes: [humanoid, beast]")
            .let { it.notPlayed.drop(2) to it.spell?.creatureTypes }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell at creatures of any type strikes every type`() {
        // Given
        val expected = emptySet<CreatureType>()

        // When
        val actual = aHoldAimedBy("creatures: 1, range: 60, side: enemy").spell?.creatureTypes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the types of creatures an area catches are told and the spell does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.targeting.creatureTypes", "creatureTypes")) to null

        // When
        val actual = aHoldAimedBy("area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true, creatureTypes: [humanoid]")
            .let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hold person strikes humanoids alone`() {
        // Given
        val expected = setOf(CreatureType.Humanoid)

        // When
        val actual = shipped<SpellEntry>("srd52:spell/hold-person").spell?.creatureTypes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell at creatures of a type the rules do not know or of no type is refused`() {
        // Given
        val rows = mapOf(
            "an unknown type" to "[dragonkin]",
            "no type" to "[]",
        )
        val expected = rows.mapValues { true }

        // When
        val actual = rows.eachRead { types ->
            toldOfASpellWith(
                "level: 1, activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy, creatureTypes: $types }, " +
                    "resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, onFail: [{ kind: applyCondition, condition: paralyzed }] } }",
            ).any { "creatureTypes" in it }
        }

        // Then
        assertRows(expected, actual)
    }
}
