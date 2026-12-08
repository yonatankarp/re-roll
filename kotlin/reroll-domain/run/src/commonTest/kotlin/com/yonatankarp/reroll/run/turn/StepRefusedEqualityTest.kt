package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

class StepRefusedEqualityTest {
    // Each pair is made apart, from parts that are equal and not the same.
    @Test
    fun `two refusals for the same reason are equal`() {
        // Given
        val pairs = mapOf(
            "another decision waits" to (
                Step.Refused.AnotherWaiting("scene:floor", "scene:bar") to
                    Step.Refused.AnotherWaiting("scene:floor", "scene:bar")
                ),
            "an option not offered" to
                (Step.Refused.NotOffered(Option.Id("vip")) to Step.Refused.NotOffered(Option.Id("vip"))),
        )
        val expected = pairs.mapValues { true }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of a refusal alone.
    @Test
    fun `a refusal differs from one for anything else`() {
        // Given
        val pairs = mapOf(
            "another decision waiting" to (
                Step.Refused.AnotherWaiting("scene:floor", "scene:bar") to
                    Step.Refused.AnotherWaiting("scene:vault", "scene:bar")
                ),
            "an answer to another decision" to (
                Step.Refused.AnotherWaiting("scene:floor", "scene:bar") to
                    Step.Refused.AnotherWaiting("scene:floor", "scene:vault")
                ),
            "the decisions the other way round" to (
                Step.Refused.AnotherWaiting("scene:floor", "scene:bar") to
                    Step.Refused.AnotherWaiting("scene:bar", "scene:floor")
                ),
            "another option not offered" to
                (Step.Refused.NotOffered(Option.Id("vip")) to Step.Refused.NotOffered(Option.Id("0"))),
        )
        val expected = pairs.mapValues { false }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }
}
