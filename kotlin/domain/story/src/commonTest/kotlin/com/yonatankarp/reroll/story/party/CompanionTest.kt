package com.yonatankarp.reroll.story.party

import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class CompanionTest {
    // "companion ..." rows of oracle-story8.ts: AdventureInfoSchema's `name` and `pronouns` are `min(1)`, so a
    // space is taken. Null is a companion TypeScript accepts.
    @Test
    fun `a companion has a name and pronouns`() {
        // Given
        val expected = mapOf(
            ("" to "she/her") to "A companion needs a name",
            (" " to "she/her") to null,
            ("Ash" to "") to "Companion Ash needs pronouns",
            ("Ash" to " ") to null,
            ("Ash" to "she/her") to null,
        )

        // When
        val actual = expected.keys.associateWith { (name, pronouns) -> refusal { Companion(name, pronouns) } }

        // Then
        assertEquals(expected, actual)
    }
}
