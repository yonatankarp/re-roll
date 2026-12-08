package com.yonatankarp.reroll.yaml.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecodedTest {
    private val noName = Flaw("name", Problem.WrongShape(Shape.Text, Shape.Absent))
    private val badId = Flaw("id", Problem.NotContentId)

    @Test
    fun `a refused value keeps its flaws when the callers list changes`() {
        // Given
        val flaws = mutableListOf(noName)
        val refused = Decoded.Refused(flaws)
        val expected = listOf(noName)

        // When
        flaws += badId
        val actual = refused.flaws

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value cannot be refused for nothing`() {
        // Given
        val expected = "A value is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Decoded.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a read value keeps what it does not play yet when the callers list changes`() {
        // Given
        val weight = NotPlayedYet("weightLb", "weightLb")
        val notPlayed = mutableListOf(weight)
        val read = Decoded.Read("a dagger", notPlayed)
        val expected = listOf(weight)

        // When
        notPlayed += NotPlayedYet("properties.1", "heavy")
        val actual = read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value read with nothing said plays all it holds`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = Decoded.Read("a dagger").notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
