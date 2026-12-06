package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.content.SystemFiles.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecodedTest {
    private val noName = Flaw("name", Problem.WrongShape(Shape.Text, Shape.Absent))
    private val badId = Flaw("id", Problem.NotContentId)

    @Test
    fun `a refused entry keeps its flaws when the callers list changes`() {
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
    fun `an entry cannot be refused for nothing`() {
        // Given
        val expected = "An entry is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Decoded.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
