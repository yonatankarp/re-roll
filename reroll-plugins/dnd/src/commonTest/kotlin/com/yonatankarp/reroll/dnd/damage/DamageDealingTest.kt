package com.yonatankarp.reroll.dnd.damage

import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import kotlin.test.Test
import kotlin.test.assertEquals

// Damage of another amount, as a feature's grows with its bearer's levels: of the same type, or of the same types picked from.

class DamageDealingTest {
    @Test
    fun `damage of another amount keeps the types its creature picks from`() {
        // Given
        val two = Amount(null, Formula(2, emptyList(), null))
        val five = Amount(null, Formula(5, emptyList(), null))
        val types = listOf(DamageType.Acid, DamageType.Cold)
        val expected = Triple(five, DamageType.Acid, types)

        // When
        val actual = Damage(two, DamageType.Acid, types).dealing(five).let { Triple(it.amount, it.type, it.types) }

        // Then
        assertEquals(expected, actual)
    }
}
