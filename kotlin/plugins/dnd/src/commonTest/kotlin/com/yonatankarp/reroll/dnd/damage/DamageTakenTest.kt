package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DamageTakenTest {
    @Test
    fun `being hurt by less than nothing cannot be built`() {
        // Given
        val expected = "A creature can't be hurt by -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DamageTaken.Hurt(-1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `being healed by less than nothing cannot be built`() {
        // Given
        val expected = "A creature can't be healed by -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DamageTaken.Healed(-1) }.message

        // Then
        assertEquals(expected, actual)
    }
}
