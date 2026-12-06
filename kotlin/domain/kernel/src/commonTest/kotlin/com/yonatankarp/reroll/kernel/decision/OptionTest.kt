package com.yonatankarp.reroll.kernel.decision

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OptionTest {
    // TypeScript DecisionSchema: an option's label is min(1) (oracle.ts "decision empty label false").
    @Test
    fun `needs a label the player can read`() {
        // Given
        val labels = listOf("", "  ")
        val expected = labels.associateWith { "Option a needs a label" }

        // When
        val actual = labels.associateWith { label ->
            assertFailsWith<IllegalArgumentException> { Option(Option.Id("a"), label) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
