package com.yonatankarp.reroll.run.turn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A refusal for another decision names the decision waiting and the one answered, and they are two.
class AnotherWaitingTest {
    // Each row breaks one thing a refusal for another decision needs.
    @Test
    fun `a refusal for another decision cannot be made without two decisions`() {
        // Given
        val table = mapOf(
            ("" to "scene:bar") to "Another decision waits only where one does",
            (" " to "scene:bar") to "Another decision waits only where one does",
            ("scene:floor" to "") to "An answer to another decision names the one it answers",
            ("scene:floor" to " ") to "An answer to another decision names the one it answers",
            ("scene:floor" to "scene:floor") to "An answer to the decision waiting is not to another",
        )
        val expected = table.values.toList()

        // When
        val actual = table.keys.map { (waiting, answered) ->
            assertFailsWith<IllegalArgumentException> { Step.Refused.AnotherWaiting(waiting, answered) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
