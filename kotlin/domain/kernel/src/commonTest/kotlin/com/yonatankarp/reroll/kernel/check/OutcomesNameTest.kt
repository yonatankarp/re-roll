package com.yonatankarp.reroll.kernel.check

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OutcomesNameTest {
    // Rule: a story's results are found by this text, so text nobody could see or type is refused. It is the rule
    // an outcome group's name had in Outcomes.
    @Test
    fun `cannot be blank`() {
        // Given
        val blank = listOf("", " ", "\t\n")
        val expected = blank.associateWith { "An outcome name can't be blank" }

        // When
        val actual = blank.associateWith { text ->
            assertFailsWith<IllegalArgumentException> { Outcomes.Name(text) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
