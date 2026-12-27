package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NotPlayedYetTest {
    @Test
    fun `a piece not played yet must be named`() {
        // Given
        val expected = "A piece not played yet is named"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { NotPlayedYet("levels.3", " ") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of a value is placed within what holds it`() {
        // Given
        val heavy = NotPlayedYet("properties.1", "heavy")
        val expected = NotPlayedYet("4.properties.1", "heavy")

        // When
        val actual = heavy.within("4")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece that is all of its value is placed where the value is`() {
        // Given
        val whole = NotPlayedYet("", "sunlight")
        val expected = NotPlayedYet("4", "sunlight")

        // When
        val actual = whole.within("4")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a piece of a value that is all of what holds it keeps its place`() {
        // Given
        val heavy = NotPlayedYet("properties.1", "heavy")
        val expected = heavy

        // When
        val actual = heavy.within("")

        // Then
        assertEquals(expected, actual)
    }
}
