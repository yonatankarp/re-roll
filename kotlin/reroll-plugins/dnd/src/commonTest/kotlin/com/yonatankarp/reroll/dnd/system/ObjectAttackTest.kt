package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The fighter on 5,5 attacks a crate beside it on 5,4 with its longsword: d20 first, then the 1d8 of damage.

class ObjectAttackTest {
    @Test
    fun `what effects add to the fighter's weapon damage is added to the damage it deals the crate`() {
        // Given
        val raging = thePlayer(SRD_FIGHTER, effects = listOf(moreDamageFrom("test:rage", 2)))
        val fight = anArenaWith(listOf(Combat.Thing(aCrate(), 10)), raging to Square(5, 5), aGoblin() to Square(20, 20))
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 9))

        // When
        val actual = fight.smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a total that meets the crate's armor class hits and deals the longsword's damage`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 7))

        // When
        val actual = theFighterBeside(aCrate(ac = 15)).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a total one short of the crate's armor class misses and deals nothing`() {
        // Given
        val expected = listOf(rolledAgainst(9, 14, 15, hit = false))

        // When
        val actual = theFighterBeside(aCrate(ac = 15)).smashing(9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 misses a crate its total would hit`() {
        // Given
        val expected = listOf(rolledAgainst(1, 6, 5, hit = false))

        // When
        val actual = theFighterBeside(aCrate(ac = 5)).smashing(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 is a critical hit that rolls the damage dice twice`() {
        // Given
        val expected = listOf(
            rolledAgainst(20, 25, 15, hit = true, critical = true),
            DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 12),
        )

        // When
        val actual = theFighterBeside(aCrate(hp = 20)).smashing(20, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate immune to slashing shrugs the hit off`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 0))

        // When
        val actual = theFighterBeside(aCrate(immune = setOf(DamageType.Slashing))).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate resisting slashing takes half the damage rounded down`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 3))

        // When
        val actual = theFighterBeside(aCrate(resists = setOf(DamageType.Slashing))).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate vulnerable to slashing takes double the damage`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 14))

        // When
        val actual = theFighterBeside(aCrate(hp = 20, vulnerable = setOf(DamageType.Slashing))).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `9 damage against a threshold of 10 is superficial and deals none`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 0))

        // When
        val actual = theFighterBeside(aCrate(hp = 20, threshold = 10)).smashing(10, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `10 damage against a threshold of 10 is dealt in full`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 10))

        // When
        val actual = theFighterBeside(aCrate(hp = 20, threshold = 10)).smashing(10, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that takes the crate to 0 hit points destroys it`() {
        // Given
        val expected = listOf(
            rolledAgainst(10, 15, 15, hit = true),
            DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 7),
            DndEvent.ObjectDestroyed(THE_CRATE, emptySet()),
        )

        // When
        val actual = theFighterBeside(aCrate(), hp = 7).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage one short of the crate's hit points leaves it standing`() {
        // Given
        val expected = listOf(rolledAgainst(10, 15, 15, hit = true), DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 7))

        // When
        val actual = theFighterBeside(aCrate(), hp = 8).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barricade destroyed opens the squares it filled`() {
        // Given
        val barricade = aCrate(Square(5, 4), Square(6, 4), fills = true)
        val expected = listOf(
            rolledAgainst(10, 15, 15, hit = true),
            DndEvent.ObjectDamaged(THE_CRATE, ActorId.PLAYER, 7),
            DndEvent.ObjectDestroyed(THE_CRATE, setOf(Square(5, 4), Square(6, 4))),
        )

        // When
        val actual = theFighterBeside(barricade, hp = 1, terrain = walledOn(Square(5, 4), Square(6, 4))).smashing(10, 4)

        // Then
        assertEquals(expected, actual)
    }
}
