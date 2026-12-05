package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DamageTakenTest {
    @Test
    fun beingHurtByLessThanNothingCannotBeBuilt() {
        // Given
        val expected = "A creature can't be hurt by -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DamageTaken.Hurt(-1) }

        // Then
        assertEquals(expected, actual.message)
    }

    @Test
    fun beingHealedByLessThanNothingCannotBeBuilt() {
        // Given
        val expected = "A creature can't be healed by -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DamageTaken.Healed(-1) }

        // Then
        assertEquals(expected, actual.message)
    }
}
