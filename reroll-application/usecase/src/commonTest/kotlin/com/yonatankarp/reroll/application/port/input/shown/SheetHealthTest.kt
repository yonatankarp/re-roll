package com.yonatankarp.reroll.application.port.input.shown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SheetHealthTest {
    @Test
    fun `a hero with every hit point has all of them left`() {
        // Given
        val health = Sheet.Health(12, 12)
        val expected = 1f

        // When
        val actual = health.share

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with none left has none of them left`() {
        // Given
        val health = Sheet.Health(0, 12)
        val expected = 0f

        // When
        val actual = health.share

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with 9 of 12 has three quarters of them left`() {
        // Given
        val health = Sheet.Health(9, 12)
        val expected = 0.75f

        // When
        val actual = health.share

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero has at least one hit point to have`() {
        // Given
        val expected = "There is at least one hit point to have, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Sheet.Health(0, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with one hit point to have may have it`() {
        // Given
        val expected = 1f

        // When
        val actual = Sheet.Health(1, 1).share

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero has no more hit points left than there are`() {
        // Given
        val expected = "Hit points left are from none to all 12, not 13"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Sheet.Health(13, 12) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero has no fewer hit points left than none`() {
        // Given
        val expected = "Hit points left are from none to all 12, not -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Sheet.Health(-1, 12) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet's health cannot be copied past what there is`() {
        // Given
        val health = Sheet.Health(12, 12)
        val expected = "Hit points left are from none to all 11, not 12"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { health.copy(max = 11) }.message

        // Then
        assertEquals(expected, actual)
    }
}
