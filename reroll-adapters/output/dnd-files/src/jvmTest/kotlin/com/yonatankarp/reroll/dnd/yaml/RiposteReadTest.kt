package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Parry that makes one of its own attacks back at the attacker once it misses, as a pirate captain's
// Riposte: the attack named among the monster's actions, with no Advantage and no approach, at the one foe. Any other
// piece beside it is told, and the action left out.

/** A Riposte of +3 against a melee hit, making [strike] back, at [targeting], with [more] effects after its own. */
private fun aRiposte(
    strike: String = "{ kind: strike, action: Claw, advantage: false, approach: false }",
    targeting: String = "{ creatures: 1, range: 120, side: enemy }",
    raise: String = "{ kind: acAgainstHit, bonus: 3 }",
) = "{ name: Riposte, activation: { cost: [reaction], trigger: { hitByAttack: true, melee: true }, targeting: $targeting, " +
    "resolution: { kind: automatic, damage: [], effects: [$raise, $strike] } } }"

private fun ripostesOf(action: String) = aMonsterWith("actions: [$A_CLAW, $action]").let { it.monster.parries to it.notPlayed.map { told -> told.piece } }

private val TOLD = emptyMap<Int, Monster.Parry>()

class RiposteReadTest {
    @Test
    fun `a riposte is read with the place of the attack it makes back and tells nothing`() {
        // Given: the Claw is printed first, at monster:0
        val expected = mapOf(1 to Monster.Parry("Riposte", 3, melee = true, strikesWith = 0)) to emptyList<String>()

        // When
        val actual = ripostesOf(aRiposte())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back its monster does not print is told by its action`() {
        // Given
        val expected = TOLD to listOf("action")

        // When
        val actual = ripostesOf(aRiposte(strike = "{ kind: strike, action: Rapier, advantage: false, approach: false }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back naming an action that is no attack, as a roar, is told by its action`() {
        // Given: the roar's push is told of the roar itself
        val expected = TOLD to listOf("forcedMove", "action")

        // When
        val read = aMonsterWith("actions: [$A_CLAW, $A_ROAR, ${aRiposte(strike = "{ kind: strike, action: Roar, advantage: false, approach: false }")}]")
        val actual = read.monster.parries to read.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back with advantage is told by it`() {
        // Given
        val expected = TOLD to listOf("advantage")

        // When
        val actual = ripostesOf(aRiposte(strike = "{ kind: strike, action: Claw, advantage: true, approach: false }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back that moves up to the attacker first is told by its approach`() {
        // Given
        val expected = TOLD to listOf("approach")

        // When
        val actual = ripostesOf(aRiposte(strike = "{ kind: strike, action: Claw, advantage: false, approach: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back beside a bonus that lasts is told by the effects`() {
        // Given
        val expected = TOLD to listOf("effects")

        // When
        val lasting = "{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 3, add: [] } } }, " +
            "duration: { until: yourNextTurnStart } }"
        val actual = ripostesOf(aRiposte(raise = lasting))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back at an ally is told by it`() {
        // Given
        val expected = TOLD to listOf("ally")

        // When
        val actual = ripostesOf(aRiposte(targeting = "{ creatures: 1, range: 120, side: ally }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back at two creatures is told by its targeting`() {
        // Given
        val expected = TOLD to listOf("targeting")

        // When
        val actual = ripostesOf(aRiposte(targeting = "{ creatures: 2, range: 120, side: enemy }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack back only at a creature seen is told by its targeting`() {
        // Given
        val expected = TOLD to listOf("targeting")

        // When
        val actual = ripostesOf(aRiposte(targeting = "{ creatures: 1, range: 120, side: enemy, seen: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped pirate captain's riposte makes its rapier back`() {
        // Given: the Rapier is the captain's first action, at monster:0
        val expected = listOf(Monster.Parry("Riposte", 3, melee = true, strikesWith = 0))

        // When
        val actual = shipped<MonsterEntry>("srd52:monster/pirate-captain").monster.parries.values.toList()

        // Then
        assertEquals(expected, actual)
    }
}
