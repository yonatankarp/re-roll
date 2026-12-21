package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.damage.DamageTaken.Hurt
import com.yonatankarp.reroll.dnd.damage.DamageType.Cold
import com.yonatankarp.reroll.dnd.damage.DamageType.Fire
import kotlin.test.Test
import kotlin.test.assertEquals

class DamageAdjustmentTest {
    @Test
    fun `a reduction of 3 takes 3 off the damage`() {
        // Given
        val expected = Hurt(4)

        // When
        val actual = damageResponse(adjustments = listOf(-3)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reduction larger than the damage leaves none and never heals`() {
        // Given
        val expected = Hurt(0)

        // When
        val actual = damageResponse(adjustments = listOf(-10)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase of 2 adds 2 to the damage`() {
        // Given
        val expected = Hurt(9)

        // When
        val actual = damageResponse(adjustments = listOf(2)).taken(7, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `several adjustments are added up before any is applied`() {
        // Given
        val table = listOf(
            listOf(-10, 5) to Hurt(2),
            listOf(-3, 1, -1) to Hurt(4),
            listOf(1, 1, 1) to Hurt(10),
        )
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (adjustments, _) ->
            damageResponse(adjustments).taken(7, Fire)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adjustments are applied before resistance halves`() {
        // Given
        val table = listOf(
            listOf(-10) to Hurt(0),
            listOf(-3) to Hurt(2),
            listOf(2) to Hurt(4),
            listOf(-10, 5) to Hurt(1),
            listOf(-3, 1, -1) to Hurt(2),
            listOf(1, 1, 1) to Hurt(5),
        )
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (adjustments, _) ->
            damageResponse(adjustments, resistances = setOf(Fire)).taken(7, Fire)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adjustments are applied before vulnerability doubles`() {
        // Given
        val table = listOf(
            listOf(-10) to Hurt(0),
            listOf(-3) to Hurt(8),
            listOf(2) to Hurt(18),
            listOf(-10, 5) to Hurt(4),
            listOf(-3, 1, -1) to Hurt(8),
            listOf(1, 1, 1) to Hurt(20),
        )
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (adjustments, _) ->
            damageResponse(adjustments, vulnerabilities = setOf(Fire)).taken(7, Fire)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adjustments are applied before damage is halved and then doubled`() {
        // Given
        val table = listOf(
            listOf(-10) to Hurt(0),
            listOf(-3) to Hurt(4),
            listOf(2) to Hurt(8),
            listOf(-10, 5) to Hurt(2),
            listOf(-3, 1, -1) to Hurt(4),
            listOf(1, 1, 1) to Hurt(10),
        )
        val expected = table.map { (_, taken) -> taken }

        // When
        val actual = table.map { (adjustments, _) ->
            damageResponse(adjustments, resistances = setOf(Fire), vulnerabilities = setOf(Fire)).taken(7, Fire)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage below zero is none whatever the defences`() {
        // Given
        val creatures = listOf(
            damageResponse(),
            damageResponse(resistances = setOf(Fire)),
            damageResponse(vulnerabilities = setOf(Fire)),
            damageResponse(resistances = setOf(Fire), vulnerabilities = setOf(Fire)),
        )
        val expected = List(creatures.size) { Hurt(0) }

        // When
        val actual = creatures.map { it.taken(-3, Fire) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase is added to damage below zero`() {
        // Given
        val expected = Hurt(2)

        // When
        val actual = damageResponse(adjustments = listOf(5)).taken(-3, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase added to damage below zero is halved by resistance`() {
        // Given
        val expected = Hurt(1)

        // When
        val actual = damageResponse(adjustments = listOf(5), resistances = setOf(Fire)).taken(-3, Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adjustment applies to fire whatever the creature does with cold`() {
        // Given
        val creatures = listOf(
            damageResponse(adjustments = listOf(-2), resistances = setOf(Cold)),
            damageResponse(adjustments = listOf(-2), vulnerabilities = setOf(Cold)),
            damageResponse(adjustments = listOf(-2), immunities = setOf(Cold)),
            damageResponse(adjustments = listOf(-2), absorbs = setOf(Cold)),
            damageResponse(
                adjustments = listOf(-2), resistances = setOf(Cold), vulnerabilities = setOf(Cold),
                immunities = setOf(Cold), absorbs = setOf(Cold),
            ),
        )
        val expected = List(creatures.size) { Hurt(5) }

        // When
        val actual = creatures.map { it.taken(7, Fire) }

        // Then
        assertEquals(expected, actual)
    }
}
