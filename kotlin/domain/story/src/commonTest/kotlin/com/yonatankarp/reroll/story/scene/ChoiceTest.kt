package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class ChoiceTest {
    // DirectChoiceSchema's and CheckChoiceSchema's label: min(1) ("direct label", "check label" rows of
    // oracle-story7b.ts). Kotlin is stricter in one way, on purpose: TypeScript takes " ", and the kernel's Option
    // takes no blank label, so a choice that could be labelled " " could never be offered.
    @Test
    fun `a choice of either kind needs a label to be read by`() {
        // Given
        val labels = listOf("", " ", "Go")
        val expected = mapOf(
            "direct" to listOf("A choice needs a label", "A choice needs a label", null),
            "check" to listOf("A choice needs a label", "A choice needs a label", null),
        )

        // When
        val actual = mapOf(
            "direct" to labels.map { refusal { choice(goto("attic"), label = it) } },
            "check" to labels.map { refusal { check("hit" to effects(goto("attic")), label = it) } },
        )

        // Then
        assertEquals(expected, actual)
    }
}
