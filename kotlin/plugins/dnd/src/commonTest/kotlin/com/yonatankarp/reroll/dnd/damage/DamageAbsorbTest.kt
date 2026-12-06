package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Healed
import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import kotlin.test.Test
import kotlin.test.assertEquals

class DamageAbsorbTest {
    @Test
    fun `a creature that absorbs fire is healed by the fire damage`() {
        // Given
        val expected = Healed(7)

        // When
        val actual = damageResponse(absorbs = setOf(Fire)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `absorbing heals by the whole amount and by nothing for damage below zero`() {
        // Given
        val creature = damageResponse(absorbs = setOf(Fire))
        val table = listOf(
            0 to Healed(0), 1 to Healed(1), 2 to Healed(2), 3 to Healed(3), 8 to Healed(8), -3 to Healed(0),
        )
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (amount, _) -> creature.taken(amount, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `absorbing comes before resistance, vulnerability and immunity`() {
        // Given
        val creatures = listOf(
            damageResponse(resistances = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(vulnerabilities = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(immunities = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(resistances = setOf(Fire), immunities = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(vulnerabilities = setOf(Fire), immunities = setOf(Fire), absorbs = setOf(Fire)),
            damageResponse(
                resistances = setOf(Fire), vulnerabilities = setOf(Fire),
                immunities = setOf(Fire), absorbs = setOf(Fire),
            ),
        )
        val expected = List(creatures.size) { Healed(7) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adjustments do not change what absorbing heals`() {
        // Given
        val creatures = listOf(
            damageResponse(adjustments = listOf(-10), absorbs = setOf(Fire)),
            damageResponse(adjustments = listOf(-3), absorbs = setOf(Fire)),
            damageResponse(adjustments = listOf(2), absorbs = setOf(Fire)),
            damageResponse(adjustments = listOf(-10, 5), absorbs = setOf(Fire)),
            damageResponse(adjustments = listOf(-3, 1, -1), absorbs = setOf(Fire)),
            damageResponse(adjustments = listOf(1, 1, 1), absorbs = setOf(Fire)),
        )
        val expected = List(creatures.size) { Healed(7) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `absorbing cold does nothing against fire`() {
        // Given
        val expected = Hurt(7)

        // When
        val actual = damageResponse(absorbs = setOf(Cold)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an absorbed type counts whether it is the first, a middle or the last of several`() {
        // Given
        val creatures = listOf(
            damageResponse(absorbs = setOf(Fire, Cold, Acid)),
            damageResponse(absorbs = setOf(Cold, Fire, Acid)),
            damageResponse(absorbs = setOf(Cold, Acid, Fire)),
        )
        val expected = List(creatures.size) { Healed(7) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }
}
