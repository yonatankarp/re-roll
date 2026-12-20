package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import kotlin.test.Test
import kotlin.test.assertEquals

// A Multiattack sentence is read against every attack a stat block prints with the action alone, played or left out,
// and a step it names that is left out is the chosen attack again; an action left out that is no such attack is not
// named. Each stat block prints a Claw first (+4, 5 feet), which plays.

private val CLAW: KnownAction.Id = KnownAction.Id.Printed(0)

// A Rake that costs the action and a use of `recharge:rake`, rolled only when a table picks it, so left out.
private const val A_ROLLED_RAKE = "{ name: Rake, recharge: 5, rolled: true, activation: { cost: [action, { resource: 'recharge:rake' }], " +
    "targeting: { creatures: 1, range: 5, side: enemy }, resolution: " +
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } } }"

// A Fire Bolt, a spell attack with the action, which the rules do not play yet.
private const val A_FIRE_BOLT = "{ name: Fire Bolt, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: spell, flatBonus: 4 }, damage: [{ amount: { dice: 1d10 }, type: fire }] } } }"

private fun routinesOf(multiattack: Int, sentence: String, vararg actions: String) =
    aMonsterWith("multiattack: $multiattack, actions: [${actions.joinToString()}], text: 'Actions Multiattack. The x makes $sentence Claw. x'")
        .monster.stats().routines

class MonsterMultiattackReadTest {
    @Test
    fun `a multiattack naming a spell attack left out makes the claw in its place`() {
        // Given
        val expected = mapOf(CLAW to listOf(CLAW, CLAW))

        // When
        val actual = routinesOf(2, "one Claw attack and one Fire Bolt attack.", A_CLAW, A_FIRE_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack names no save left out`() {
        // Given
        val expected = mapOf(CLAW to listOf(CLAW, CLAW))

        // When
        val actual = routinesOf(3, "two Claw attacks and one Roar attack.", A_CLAW, A_ROAR)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack names no attack left out that spends a use besides the action`() {
        // Given
        val expected = mapOf(CLAW to listOf(CLAW))

        // When
        val actual = routinesOf(2, "one Claw attack and one Rake attack.", A_CLAW, A_ROLLED_RAKE)

        // Then
        assertEquals(expected, actual)
    }
}
