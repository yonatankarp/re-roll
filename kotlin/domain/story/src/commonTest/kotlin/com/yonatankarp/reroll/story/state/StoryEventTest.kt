package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import kotlin.test.Test
import kotlin.test.assertEquals

// Kotlin is tighter than TypeScript here on purpose. The event schemas in engine/kernel/events.ts take any integer,
// but no event TypeScript emits holds these values, and an event that can't hold them is what keeps a story from
// ever being folded into a clock below 0 or a debt.
class StoryEventTest {
    // runApplyEffects in engine/story/runtime.ts: a clock starts at 0 and advances by 1 or more, up to a max of 1
    // or more, so it is never advanced to less than 1.
    @Test
    fun `a clock advances to at least one`() {
        // Given
        val expected = mapOf(
            -1 to "Clock dread can't have advanced to -1",
            0 to "Clock dread can't have advanced to 0",
            1 to null,
            2 to null,
        )

        // When
        val actual = expected.keys.associateWith { value -> refusal { clockAdvanced("dread", value) } }

        // Then
        assertEquals(expected, actual)
    }

    // runApplyEffects: `Math.max(0, …)`, "a party can't owe" (tests/engine.test.ts "party resources": 50 gold less
    // 500 is 0).
    @Test
    fun `a resource is never owed`() {
        // Given
        val expected = mapOf(
            -2 to "The party can't owe: resource gold can't be at -2",
            -1 to "The party can't owe: resource gold can't be at -1",
            0 to null,
            1 to null,
        )

        // When
        val actual = expected.keys.associateWith { value -> refusal { resourceAdjusted("gold", value) } }

        // Then
        assertEquals(expected, actual)
    }
}
