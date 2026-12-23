package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import kotlin.test.Test
import kotlin.test.assertEquals

// A Multiattack sentence is read against every attack a stat block prints with the action alone, played or left out,
// and a step it names that is left out is skipped; an action left out that is no such attack is not
// named. Each stat block prints a Claw first (+4, 5 feet), which plays.

private val CLAW: KnownAction.Id = KnownAction.Id.Printed(0)

// A Rake that costs the action and a use of `recharge:rake`, rolled only when a table picks it, so left out.
private const val A_ROLLED_RAKE = "{ name: Rake, recharge: 5, rolled: true, activation: { cost: [action, { resource: 'recharge:rake' }], " +
    "targeting: { creatures: 1, range: 5, side: enemy }, resolution: " +
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6 }, type: slashing }] } } }"

// A Fire Bolt, a spell attack with the action, its bonus worked out from Intelligence, which the rules do not play yet.
private const val A_FIRE_BOLT = "{ name: Fire Bolt, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: spell, ability: int }, damage: [{ amount: { dice: 1d10 }, type: fire }] } } }"

// An Ice Knife, a spell attack with the action at its printed +4, which plays.
private const val AN_ICE_KNIFE = "{ name: Ice Knife, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: spell, flatBonus: 4 }, damage: [{ amount: { dice: 1d10 }, type: piercing }] } } }"

// A Ray Volley, which costs the action and shoots three rays, each picked by a roll among the stat block's rays.
private const val RAY_VOLLEY = "{ name: Ray Volley, activation: { cost: [action], targeting: { creatures: 1, range: 120, side: enemy }, " +
    "resolution: { kind: automatic, damage: [], effects: [{ kind: randomAction, of: [Dread Ray], times: 3 }] } } }"

// A Dread Ray, a save rolled only when the Ray Volley picks it.
private const val A_RAY = "{ name: Dread Ray, rolled: true, activation: { cost: [], targeting: { creatures: 1, range: 120, side: enemy }, " +
    "resolution: { kind: save, ability: wis, dc: { base: 16 }, onFail: [{ kind: applyCondition, condition: frightened, duration: { minutes: 1 } }] } } }"

private fun routinesOf(multiattack: Int, sentence: String, vararg actions: String) =
    aMonsterWith("multiattack: $multiattack, actions: [${actions.joinToString()}], text: 'Actions Multiattack. The x makes $sentence Claw. x'")
        .monster.stats().routines

class MonsterMultiattackReadTest {
    @Test
    fun `a multiattack naming a spell attack left out skips it and makes the claw once`() {
        // Given
        val expected = mapOf(CLAW to listOf(CLAW))

        // When
        val actual = routinesOf(2, "one Claw attack and one Fire Bolt attack.", A_CLAW, A_FIRE_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack naming a spell attack that plays makes it beside the claw`() {
        // Given
        val iceKnife = KnownAction.Id.Printed(1)
        val expected = mapOf(CLAW to listOf(CLAW, iceKnife), iceKnife to listOf(CLAW, iceKnife))

        // When
        val actual = routinesOf(2, "one Claw attack and one Ice Knife attack.", A_CLAW, AN_ICE_KNIFE)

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

    @Test
    fun `a ray volley used three times joins no routine that would make nine rays`() {
        // Given: the count of uses of an action that makes three rays itself; until that action plays and a routine
        // counts it once, it joins no routine, and the Bite is made once
        val eye = aMonsterWith(
            "multiattack: 1, actions: [$A_BITE, $RAY_VOLLEY, $A_RAY], text: 'Actions Multiattack. The eye uses Ray Volley three times. Bite. x'",
        )
        val bite: KnownAction.Id = KnownAction.Id.Printed(0)
        val expected = mapOf(bite to listOf(bite))

        // When
        val actual = eye.monster.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
