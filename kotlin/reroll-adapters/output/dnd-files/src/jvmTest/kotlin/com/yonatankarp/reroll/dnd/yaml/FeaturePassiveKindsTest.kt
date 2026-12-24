package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// Each kind of passive the rules play is read to their own, and a piece of it they do not play leaves it out whole.
class FeaturePassiveKindsTest {
    @Test
    fun `the passives with nothing to say play as they are named`() {
        // Given
        val expected = listOf(Passive.SavageAttacker, Passive.PotentCantrip, Passive.MartialTraining, Passive.InitiativeAdvantage)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: savageAttacker }", "{ kind: potentCantrip }", "{ kind: martialTraining }", "{ kind: initiativeAdvantage }",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical range and darkvision keep their numbers`() {
        // Given
        val expected = listOf(Passive.CriticalRange(D20Face.of(18)), Passive.Darkvision(90))

        // When
        val actual = aFeatureWithPassives("{ kind: criticalRange, from: 18 }", "{ kind: seesInDarkness, feet: 90 }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision sense modifier plays as darkvision`() {
        // Given
        val expected = listOf<Passive>(Passive.Darkvision(60))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: sense, sense: darkvision, feet: 60 } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another sense or darkvision extending the bearer's own is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(
            NotPlayedYet("passives.0.modifier.sense", "blindsight"),
            NotPlayedYet("passives.1.modifier.extend", "extend"),
        )

        // When
        val read = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: sense, sense: blindsight, feet: 10 } }",
            "{ kind: modifier, modifier: { kind: sense, sense: darkvision, feet: 60, extend: 60 } }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical range only against some creatures is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.against", "against"))

        // When
        val read = aFeatureWithPassives("{ kind: criticalRange, from: 19, against: ['srd52:monster/zombie'] }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rescued check keeps its dice and the pool it spends`() {
        // Given
        val expected = listOf<Passive>(Passive.RescuedCheck(DiceExpression.of("1d8"), Pool.of("inspiration")))

        // When
        val actual = aFeatureWithPassives("{ kind: checkRescue, bonusDice: 1d8, resource: inspiration, keep: true }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rescue that spends its use when the check still fails is told`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0", "checkRescue"))

        // When
        val read = aFeatureWithPassives("{ kind: checkRescue, bonusDice: 1d8, resource: inspiration }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extra damage once a turn with advantage or an ally plays as sneak attack`() {
        // Given
        val expected = listOf<Any>("sneak attack" to 28)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: extraDamage, dice: 1d6, diceCount: sneakAttackD6, when: advantageOrAlly, oncePerTurn: true }",
        ).passives.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extra damage on every hit is told`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0", "extraDamage"))

        // When
        val actual = aFeatureWithPassives("{ kind: extraDamage, dice: 1d6, diceCount: sneakAttackD6, when: advantageOrAlly }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extra damage on another condition is told by it`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.when", "targetHurt"))

        // When
        val actual = aFeatureWithPassives(
            "{ kind: extraDamage, dice: 1d6, diceCount: sneakAttackD6, when: targetHurt, oncePerTurn: true }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each kind of passive keeps what is written of it`() {
        // Given
        val rows = mapOf(
            "bonus tactics keep the tactics written" to ("{ kind: bonusTactics, tactics: [dodge, hide] }" to listOf<Any>(setOf(Tactic.Dodge, Tactic.Hide))),
            "healing by spells with the slot's level added keeps its bonus" to ("{ kind: spellHealing, bonus: { base: 2 }, perSlot: true, slot: true }" to listOf<Any>("slot healing" to 2)),
            "armour training keeps its types" to ("{ kind: armorTraining, armor: [heavy] }" to listOf<Any>(setOf(Armor.Type.Heavy))),
            "tool proficiency keeps its tools" to
                ("{ kind: toolProficiency, tools: ['a:item/picks', 'a:item/kit'] }" to listOf<Any>(listOf("a:item/picks", "a:item/kit"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aFeatureWithPassives(row.first).passives.map(::seen) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `bonus tactics with a tactic not played are told and left out whole`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.tactics.1", "search"))

        // When
        val read = aFeatureWithPassives("{ kind: bonusTactics, tactics: [dash, search] }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jump by dexterity after the usual run-up plays`() {
        // Given
        val expected = listOf<Passive>(Passive.JumpsByDexterity)

        // When
        val actual = aFeatureWithPassives("{ kind: jump, runUp: 10, ability: dex }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jump by dexterity after another run-up is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0", "runUp"))

        // When
        val read = aFeatureWithPassives("{ kind: jump, runUp: 5, ability: dex }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `slot recovery keeps its budget and its pool`() {
        // Given
        val expected = listOf<Any>(Pool.of("arcane-recovery") to 4)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: slotRecovery, levels: { add: [{ kind: classLevel, class: 'srd52:class/wizard', half: true, roundUp: true }] }, resource: arcane-recovery }",
        ).passives.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing by spells without the slot's level is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0", "spellHealing"))

        // When
        val read = aFeatureWithPassives("{ kind: spellHealing, bonus: { base: 2 }, slot: true }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour training with shields is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.armor.1", "shield"))

        // When
        val read = aFeatureWithPassives("{ kind: armorTraining, armor: [medium, shield] }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a passive of a kind not played is told at its place and the others play`() {
        // Given
        val unplayed = "{ kind: spellTurning }"
        val potent = "{ kind: potentCantrip }"
        val savage = "{ kind: savageAttacker }"
        val table = listOf(
            listOf(unplayed, potent, savage) to (listOf(Passive.PotentCantrip, Passive.SavageAttacker) to NotPlayedYet("passives.0", "spellTurning")),
            listOf(potent, unplayed, savage) to (listOf(Passive.PotentCantrip, Passive.SavageAttacker) to NotPlayedYet("passives.1", "spellTurning")),
            listOf(potent, savage, unplayed) to (listOf(Passive.PotentCantrip, Passive.SavageAttacker) to NotPlayedYet("passives.2", "spellTurning")),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (passives, _) ->
            aFeatureWithPassives(*passives.toTypedArray()).let { it.passives to it.notPlayed.single() }
        }

        // Then
        assertEquals(expected, actual)
    }
}
