package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import com.yonatankarp.reroll.dnd.damage.DamageType.Piercing
import com.yonatankarp.reroll.dnd.damage.DamageType.Slashing
import kotlin.test.Test
import kotlin.test.assertEquals

// A Resistance or Immunity held only against nonmagical attacks counts for a nonmagical attack's damage of its type,
// and for no other damage.
class NonmagicalDefenceTest {
    @Test
    fun `a resistance only against nonmagical attacks halves a nonmagical attack's damage, rounded down`() {
        // Given
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing))
        val expected = DamageTaken.Hurt(4)

        // When
        val actual = creature.taken(9, Slashing, nonmagicalAttack = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance only against nonmagical attacks leaves damage from anything else whole`() {
        // Given
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing))
        val expected = DamageTaken.Hurt(9)

        // When
        val actual = creature.taken(9, Slashing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity only against nonmagical attacks takes none of a nonmagical attack's damage and all of any other`() {
        // Given
        val creature = damageResponse(nonmagicalImmunities = setOf(Piercing))
        val expected = DamageTaken.Hurt(0) to DamageTaken.Hurt(9)

        // When
        val actual = creature.taken(9, Piercing, nonmagicalAttack = true) to creature.taken(9, Piercing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a nonmagical attack of a type defended only against nonmagical attacks of another is taken whole`() {
        // Given
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing), nonmagicalImmunities = setOf(Piercing))
        val expected = DamageTaken.Hurt(9)

        // When
        val actual = creature.taken(9, Fire, nonmagicalAttack = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resisting a type outright and only against nonmagical attacks halves a nonmagical attack once`() {
        // Given
        val creature = damageResponse(resistances = setOf(Slashing), nonmagicalResistances = setOf(Slashing))
        val expected = DamageTaken.Hurt(4)

        // When
        val actual = creature.taken(9, Slashing, nonmagicalAttack = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resisting more, as a raging or petrified creature does, keeps the defences only against nonmagical attacks`() {
        // Given
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing), nonmagicalImmunities = setOf(Piercing))
        val expected = DamageTaken.Hurt(4) to DamageTaken.Hurt(0)

        // When
        val raging = creature.resisting(setOf(Fire))
        val actual = raging.taken(9, Slashing, nonmagicalAttack = true) to raging.taken(9, Piercing, nonmagicalAttack = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a nonmagical attack's types the one defended only against nonmagical attacks is taken the least`() {
        // Given: slashing resisted and piercing immune only against nonmagical attacks, so fire is picked for a nonmagical
        // attack, and for any other the first written
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing), nonmagicalImmunities = setOf(Piercing))
        val expected = listOf(Fire, Slashing, Slashing, Piercing)

        // When
        val actual = listOf(
            creature.mostTakenOf(listOf(Piercing, Slashing, Fire), nonmagicalAttack = true),
            creature.mostTakenOf(listOf(Piercing, Slashing), nonmagicalAttack = true),
            creature.mostTakenOf(listOf(Slashing, Piercing, Fire)),
            creature.mostTakenOf(listOf(Piercing, Slashing, Fire)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the average a nonmagical attack deals is halved and nothing, as its damage is`() {
        // Given
        val creature = damageResponse(nonmagicalResistances = setOf(Slashing), nonmagicalImmunities = setOf(Piercing))
        val expected = listOf(3.0, 0.0, 7.5, 7.5)

        // When
        val actual = listOf(
            creature.takenOnAverage(7.5, Slashing, nonmagicalAttack = true),
            creature.takenOnAverage(7.5, Piercing, nonmagicalAttack = true),
            creature.takenOnAverage(7.5, Slashing),
            creature.takenOnAverage(7.5, Piercing),
        )

        // Then
        assertEquals(expected, actual)
    }
}
