package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class StoryEffectTest {
    // StoryEffectSchema's advanceClock: by is min(1) ("by" rows of oracle-story.ts).
    @Test
    fun aClockOnlyRunsForward() {
        // Given
        val expected =
            mapOf(-1 to "Clock dread can't advance by -1", 0 to "Clock dread can't advance by 0", 1 to null, 2 to null)

        // When
        val actual = expected.keys.associateWith { by -> refusal { StoryEffect.AdvanceClock(clockId("dread"), by) } }

        // Then
        assertEquals(expected, actual)
    }
}
