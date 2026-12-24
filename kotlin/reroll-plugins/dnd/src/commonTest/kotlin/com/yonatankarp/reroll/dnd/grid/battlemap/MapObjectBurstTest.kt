package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// The burst an object goes off in as it is destroyed: 10 feet, a Dexterity save against DC 15 or 4d6 lightning.

private val A_BOLT = MapObject.Burst(10, Ability.Dexterity, Dc.of(15), DiceExpression(4, Die.D6), DamageType.Lightning, half = true)

private fun aCrate(burst: MapObject.Burst?) =
    MapObject(MapObject.Id("crate"), setOf(Square(1, 1)), 15, 10, emptySet(), emptySet(), emptySet(), null, false, burst)

class MapObjectBurstTest {
    @Test
    fun `a burst reaches at least a foot`() {
        // Given
        val expected = "A burst reaches 1 foot or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { A_BOLT.copy(radius = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate that bursts is not the same crate as one that does not`() {
        // Given
        val expected = aCrate(burst = null)

        // When
        val actual = aCrate(A_BOLT)

        // Then
        assertNotEquals(expected, actual)
    }
}
