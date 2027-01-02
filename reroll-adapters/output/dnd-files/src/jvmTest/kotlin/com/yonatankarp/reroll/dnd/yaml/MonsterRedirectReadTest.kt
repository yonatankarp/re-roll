package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that hands an attack on to an ally, as a goblin boss's Redirect Attack: its Reaction alone,
// set off by an attack roll against it, the one swap. Any other piece beside it is told, and the action left out.

/** A Redirect Attack set off as [trigger], costing [cost], doing [effects], with [keys] before its activation. */
private fun aRedirect(
    trigger: String = "{ attacked: true }",
    cost: String = "[reaction]",
    effects: String = "[{ kind: redirect }]",
    keys: String = "",
) = "{ name: Redirect Attack, $keys activation: { cost: $cost, trigger: $trigger, targeting: { self: true }, " +
    "resolution: { kind: automatic, effects: $effects } } }"

private fun redirectsOf(action: String) = aMonsterWith("actions: [$A_CLAW, $action]").let { it.monster.redirects to it.notPlayed.map { told -> told.piece } }

private val TOLD = emptyMap<Int, Monster.Redirect>()

class MonsterRedirectReadTest {
    @Test
    fun `a redirect attack is read at its place and tells nothing`() {
        // Given
        val expected = mapOf(1 to Monster.Redirect("Redirect Attack")) to emptyList<String>()

        // When
        val actual = redirectsOf(aRedirect())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap only with a charmed creature is told by it`() {
        // Given
        val expected = TOLD to listOf("charmed")

        // When
        val actual = redirectsOf(aRedirect(effects = "[{ kind: redirect, charmed: true }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another effect beside the swap is told by the effects`() {
        // Given
        val expected = TOLD to listOf("effects")

        // When
        val actual = redirectsOf(aRedirect(effects = "[{ kind: redirect }, { kind: redirect }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trigger other than an attack roll against it is told whole`() {
        // Given
        val expected = TOLD to listOf("hitByAttack", "trigger")

        // When
        val actual = redirectsOf(aRedirect(trigger = "{ hitByAttack: true }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect spending a use of a pool is told by its cost`() {
        // Given
        val expected = TOLD to listOf("cost")

        // When
        val actual = redirectsOf(aRedirect(cost = "[reaction, { resource: 'day:a' }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect used so many times a day is told by its uses`() {
        // Given
        val expected = TOLD to listOf("perDay")

        // When
        val actual = redirectsOf(aRedirect(keys = "perDay: 1,"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect that recharges is told by its recharge`() {
        // Given
        val expected = TOLD to listOf("recharge")

        // When
        val actual = redirectsOf(aRedirect(keys = "recharge: 5,"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped goblin boss's redirect attack plays and tells nothing`() {
        // Given
        val expected = listOf(Monster.Redirect("Redirect Attack")) to emptyList<String>()

        // When
        val boss = shipped<MonsterEntry>("srd52:monster/goblin-boss")
        val actual = boss.monster.redirects.values.toList() to boss.notPlayed.map { it.piece }

        // Then
        assertEquals(expected, actual)
    }
}
