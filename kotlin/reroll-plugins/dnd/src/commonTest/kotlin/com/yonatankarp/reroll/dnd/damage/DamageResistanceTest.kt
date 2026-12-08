package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Acid
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import kotlin.test.Test
import kotlin.test.assertEquals

class DamageResistanceTest {
    @Test
    fun `a creature with no defences takes the damage as it was dealt`() {
        // Given
        val expected = Hurt(7)

        // When
        val actual = damageResponse().taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no defences takes any amount as it was dealt`() {
        // Given
        val creature = damageResponse()
        val table = listOf(0 to Hurt(0), 1 to Hurt(1), 2 to Hurt(2), 3 to Hurt(3), 8 to Hurt(8))
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (amount, _) -> creature.taken(amount, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance halves the damage and rounds down`() {
        // Given
        val expected = Hurt(3)

        // When
        val actual = damageResponse(resistances = setOf(Fire)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance leaves nothing of 1 damage and half of an even amount`() {
        // Given
        val creature = damageResponse(resistances = setOf(Fire))
        val table = listOf(0 to Hurt(0), 1 to Hurt(0), 2 to Hurt(1), 3 to Hurt(1), 8 to Hurt(4))
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (amount, _) -> creature.taken(amount, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance to cold does nothing against fire`() {
        // Given
        val expected = Hurt(7)

        // When
        val actual = damageResponse(resistances = setOf(Cold)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance counts whether it is the first, a middle or the last of several`() {
        // Given
        val creatures = listOf(
            damageResponse(resistances = setOf(Fire, Cold, Acid)),
            damageResponse(resistances = setOf(Cold, Fire, Acid)),
            damageResponse(resistances = setOf(Cold, Acid, Fire)),
        )
        val expected = List(creatures.size) { Hurt(3) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance halves damage of each type the rules name`() {
        // Given
        val types = DamageType.entries
        val expected = List(13) { Hurt(4) }

        // When
        val actual = types.map { damageResponse(resistances = setOf(it)).taken(9, it) }

        // Then
        assertEquals(expected, actual)
    }
}
