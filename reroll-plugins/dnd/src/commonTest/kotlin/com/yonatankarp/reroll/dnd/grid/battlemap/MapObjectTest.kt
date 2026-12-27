package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// What an object's defences make of damage: every object has Immunity to Poison and Psychic damage.

private val A_CRATE = MapObject(MapObject.Id("crate"), setOf(Square(1, 1)), 15, 10, emptySet(), emptySet(), emptySet(), null, false)

class MapObjectTest {
    @Test
    fun `an object takes no poison damage though nothing is written of it`() {
        // Given
        val expected = DamageTaken.Hurt(0)

        // When
        val actual = A_CRATE.defences.taken(8, DamageType.Poison)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object takes no psychic damage though nothing is written of it`() {
        // Given
        val expected = DamageTaken.Hurt(0)

        // When
        val actual = A_CRATE.defences.taken(8, DamageType.Psychic)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object takes other damage in full`() {
        // Given
        val expected = DamageTaken.Hurt(8)

        // When
        val actual = A_CRATE.defences.taken(8, DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }
}
