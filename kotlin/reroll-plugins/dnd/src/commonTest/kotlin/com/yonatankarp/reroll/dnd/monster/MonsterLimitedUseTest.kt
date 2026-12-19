package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.action.KnownAction
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action of limited use: the ape's Rock (Recharge 6) costs one of its uses besides the action, and is no
// part of a Multiattack routine even where the Multiattack sentence names it.

class MonsterLimitedUseTest {
    @Test
    fun `the ape's fist costs the action and its rock a use besides`() {
        // Given
        val expected = listOf(KnownAction.Cost.Action, KnownAction.Cost.ActionAndUse)

        // When
        val actual = SrdMonsters.ape.stats().actions.map { it.cost }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack naming the rock makes its fist alone`() {
        // Given
        val printing = Monster(
            12, 19, SrdMonsters.ape.stats().abilities, 2, 2, SrdMonsters.ape.actions,
            "Actions Multiattack. The ape makes one Fist attack and one Rock attack. Fist. x",
            initiative = 2, speed = 30, damageResponse = SrdMonsters.ape.damageResponse, advantageDamage = null,
            bonusTactics = emptySet(), creatureType = Monster.CreatureType.Beast,
        )
        val expected = mapOf(place(0) to listOf(place(0)))

        // When
        val actual = printing.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
