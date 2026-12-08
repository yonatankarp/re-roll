package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import kotlin.test.Test
import kotlin.test.assertEquals

class DamageImmunityTest {
    @Test
    fun `an immune creature takes no damage`() {
        // Given
        val expected = Hurt(0)

        // When
        val actual = damageResponse(immunities = setOf(Fire)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immune creature takes none of any amount`() {
        // Given
        val creature = damageResponse(immunities = setOf(Fire))
        val table = listOf(0 to Hurt(0), 1 to Hurt(0), 2 to Hurt(0), 3 to Hurt(0), 8 to Hurt(0), -3 to Hurt(0))
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (amount, _) -> creature.taken(amount, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `immunity stands whatever resistance or vulnerability the creature also has`() {
        // Given
        val creatures = listOf(
            damageResponse(resistances = setOf(Fire), immunities = setOf(Fire)),
            damageResponse(vulnerabilities = setOf(Fire), immunities = setOf(Fire)),
            damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire), immunities = setOf(Fire)),
        )
        val expected = List(creatures.size) { Hurt(0) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `immunity to cold does nothing against fire`() {
        // Given
        val expected = Hurt(7)

        // When
        val actual = damageResponse(immunities = setOf(Cold)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity counts whether it is the first, a middle or the last of several`() {
        // Given
        val creatures = listOf(
            damageResponse(immunities = setOf(Fire, Cold, Acid)),
            damageResponse(immunities = setOf(Cold, Fire, Acid)),
            damageResponse(immunities = setOf(Cold, Acid, Fire)),
        )
        val expected = List(creatures.size) { Hurt(0) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no adjustment gives an immune creature damage`() {
        // Given
        val creatures = listOf(
            damageResponse(adjustments = listOf(-10), immunities = setOf(Fire)),
            damageResponse(adjustments = listOf(-3), immunities = setOf(Fire)),
            damageResponse(adjustments = listOf(2), immunities = setOf(Fire)),
            damageResponse(adjustments = listOf(-10, 5), immunities = setOf(Fire)),
            damageResponse(adjustments = listOf(-3, 1, -1), immunities = setOf(Fire)),
            damageResponse(adjustments = listOf(1, 1, 1), immunities = setOf(Fire)),
        )
        val expected = List(creatures.size) { Hurt(0) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }
}
