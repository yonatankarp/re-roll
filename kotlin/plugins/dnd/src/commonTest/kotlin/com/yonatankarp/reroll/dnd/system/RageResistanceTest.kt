package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Rage's Resistance: while raging, the barbarian takes half of Bludgeoning, Piercing and Slashing damage, rounded down,
// and all of any other. A goblin's scimitar (1d6+2 Slashing), or a made-up goblin's that adds 1d4 Poison, hitting it.

private val PLAYER = ActorId.PLAYER

private val TWO_PART = testMonster("two-part")

class RageResistanceTest {
    private val calm = aBarbarian()
    private val raging = aBarbarian(*raged(101).toTypedArray())

    @Test
    fun `a calm barbarian takes all of a scimitar's slashing`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 7, DamageType.Slashing)), listOf(5))

        // When
        val actual = dealtIn(aGoblinBesideTheBarbarian(calm), GOBLIN, SCIMITAR, PLAYER, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian takes half of a scimitar's slashing, rounded down`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 3, DamageType.Slashing)), listOf(5))

        // When
        val actual = dealtIn(aGoblinBesideTheBarbarian(raging), GOBLIN, SCIMITAR, PLAYER, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian takes half of an even scimitar hit`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 4, DamageType.Slashing)), listOf(6))

        // When
        val actual = dealtIn(aGoblinBesideTheBarbarian(raging), GOBLIN, SCIMITAR, PLAYER, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a raging barbarian takes all of the poison beside halved slashing`() {
        // Given
        val goblin = aGoblin(statBlock = TWO_PART)
        val expected = Dealt(listOf(damagedBy(PLAYER, 3, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Poison)), listOf(5, 3))

        // When
        val actual = dealtIn(aGoblinBesideTheBarbarian(raging, goblin), GOBLIN, SCIMITAR, PLAYER, 5, 3)

        // Then
        assertEquals(expected, actual)
    }
}
