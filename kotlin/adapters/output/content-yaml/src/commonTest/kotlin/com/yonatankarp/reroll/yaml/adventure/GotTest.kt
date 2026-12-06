package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GotTest {
    private val noSlug = Flaw("id", Problem.NotSlug)
    private val tooShort = Flaw("text", Problem.TooShort(1))

    @Test
    fun `a value cannot be flawed by nothing`() {
        // Given
        val expected = "A value is flawed by something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Got.Flawed(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flawed value keeps its flaws when the callers list changes`() {
        // Given
        val flaws = mutableListOf(noSlug)
        val flawed = Got.Flawed(flaws)
        val expected = listOf(noSlug)

        // When
        flaws += tooShort
        val actual = flawed.flaws

        // Then
        assertEquals(expected, actual)
    }
}
