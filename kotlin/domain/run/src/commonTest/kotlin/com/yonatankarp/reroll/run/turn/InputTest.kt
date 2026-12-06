package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.fixtures.omens
import com.yonatankarp.reroll.run.fixtures.pace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InputTest {
    // Each pair is made apart, from parts that are equal and not the same.
    @Test
    fun `two inputs that say the same are equal`() {
        // Given
        val pairs = mapOf(
            "a start" to
                (Input.Start(mapOf(pace("swift"), omens("some"))) to Input.Start(mapOf(omens("some"), pace("swift")))),
            "an answer" to
                (Input.Answer("scene:floor", Option.Id("bet")) to Input.Answer("scene:floor", Option.Id("bet"))),
        )
        val expected = pairs.mapValues { true }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of an input alone.
    @Test
    fun `an input differs from one that says anything else`() {
        // Given
        val pairs = mapOf(
            "a start with another option" to (Input.Start(mapOf(pace("swift"))) to Input.Start(mapOf(pace("slow")))),
            "a start with one setting fewer" to
                (Input.Start(mapOf(pace("swift"), omens("some"))) to Input.Start(mapOf(pace("swift")))),
            "an answer to another decision" to
                (Input.Answer("scene:floor", Option.Id("bet")) to Input.Answer("scene:bar", Option.Id("bet"))),
            "an answer with another option" to
                (Input.Answer("scene:floor", Option.Id("bet")) to Input.Answer("scene:floor", Option.Id("dice"))),
        )
        val expected = pairs.mapValues { false }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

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
