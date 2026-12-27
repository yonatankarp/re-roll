package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.omens
import com.yonatankarp.reroll.run.fixtures.pace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InputTest {
    @Test
    fun `a start keeps its settings when the callers map changes`() {
        // Given
        val given = mutableMapOf(pace("swift"), omens("some"))
        val start = Input.Start(given)
        val expected = mapOf(pace("swift"), omens("some"))

        // When
        given.remove(pace("swift").first)
        given += omens("none")
        val actual = start.settings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer naming no decision cannot be made`() {
        // Given
        val expected = "An answer needs the id of the decision it answers"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Input.Answer(" ", Option.Id("bet")) }.message

        // Then
        assertEquals(expected, actual)
    }
}
