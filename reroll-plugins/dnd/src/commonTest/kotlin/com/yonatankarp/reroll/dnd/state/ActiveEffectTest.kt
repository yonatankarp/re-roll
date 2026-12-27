package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ActiveEffectTest {
    @Test
    fun `an effect's source is any name that is not blank`() {
        // Given
        val names = listOf("spell:hold-person", "x", "", " ", "\t")
        val expected = listOf("spell:hold-person", "x", null, null, null)

        // When
        val actual = names.map { ActiveEffect.Source.parse(it)?.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for a blank source fails`() {
        // Given
        val expected = "An effect's source has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ActiveEffect.Source.of(" ") }.message

        // Then
        assertEquals(expected, actual)
    }
}
