package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Rage Damage: while raging, the barbarian's weapon attacks made with Strength deal 2 more damage, added once to the
// first damage and never doubled; attacks made with Dexterity gain nothing. Its Savage Attacker already used this turn
// unless a test says otherwise, beside a goblin at 40 Hit Points.

private fun hitTheGoblin(barbarian: Actor, action: KnownAction.Id, vararg faces: Int, critical: Boolean = false) =
    dealtIn(aGoblinBesideTheBarbarian(barbarian, aGoblin(hp = 40)), ActorId.PLAYER, action, GOBLIN, *faces, critical = critical)

private fun Actor.savageAttackerUsed() = copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK))

private val calm = aBarbarian().savageAttackerUsed()

private val raging = aBarbarian(*raged(101).toTypedArray()).savageAttackerUsed()

class RageDamageTest {
    @Test
    fun `a calm barbarian's longsword deals its die and its strength`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 8, DamageType.Slashing)), listOf(5))

        // When
        val actual = hitTheGoblin(calm, LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's longsword deals 2 more`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(5))

        // When
        val actual = hitTheGoblin(raging, LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging critical hit doubles the dice but not the rage damage`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 13, DamageType.Slashing, critical = true)), listOf(5, 3))

        // When
        val actual = hitTheGoblin(raging, LONGSWORD, 5, 3, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's finesse dagger goes by its strength and deals 2 more`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 7, DamageType.Piercing)), listOf(2))

        // When
        val actual = hitTheGoblin(raging, DAGGER, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's thrown dagger deals 2 more`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 7, DamageType.Piercing)), listOf(2))

        // When
        val actual = hitTheGoblin(raging, THROWN_DAGGER, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's unarmed strike deals 2 more`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Bludgeoning)), emptyList())

        // When
        val actual = hitTheGoblin(raging, UNARMED_STRIKE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian's shortbow goes by dexterity and deals nothing more`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 5, DamageType.Piercing)), listOf(4))

        // When
        val actual = hitTheGoblin(raging, SHORTBOW, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dexterous raging barbarian's dagger goes by dexterity and deals nothing more`() {
        // Given
        val dexterous = aDexterousBarbarian(*raged(101).toTypedArray()).savageAttackerUsed()
        val expected = Dealt(listOf(damagedBy(GOBLIN, 5, DamageType.Piercing)), listOf(2))

        // When
        val actual = hitTheGoblin(dexterous, DAGGER, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second bonus from rage's own source is not added again`() {
        // Given
        val doubled = aBarbarian(*(raged(101) + moreDamageFrom("feature:srd52:feature/rage:0", 3)).toTypedArray()).savageAttackerUsed()
        val expected = Dealt(listOf(damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(5))

        // When
        val actual = hitTheGoblin(doubled, LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus from another source after rage's is added too`() {
        // Given
        val stacked = aBarbarian(*(raged(101) + moreDamageFrom("test:bonus", 3)).toTypedArray()).savageAttackerUsed()
        val expected = Dealt(listOf(damagedBy(GOBLIN, 13, DamageType.Slashing)), listOf(5))

        // When
        val actual = hitTheGoblin(stacked, LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus from another source before rage's is added too`() {
        // Given
        val stacked = aBarbarian(*(listOf(moreDamageFrom("test:bonus", 3)) + raged(101)).toTypedArray()).savageAttackerUsed()
        val expected = Dealt(listOf(damagedBy(GOBLIN, 13, DamageType.Slashing)), listOf(5))

        // When
        val actual = hitTheGoblin(stacked, LONGSWORD, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker keeps the higher die and rage damage is added after`() {
        // Given
        val savage = aBarbarian(*raged(101).toTypedArray())
        val expected = Dealt(listOf(savageAttackerUsed(ActorId.PLAYER), damagedBy(GOBLIN, 11, DamageType.Slashing)), listOf(2, 6))

        // When
        val actual = hitTheGoblin(savage, LONGSWORD, 2, 6)

        // Then
        assertEquals(expected, actual)
    }
}
