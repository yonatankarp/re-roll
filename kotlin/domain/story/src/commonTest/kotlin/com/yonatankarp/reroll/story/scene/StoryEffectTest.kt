package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.flagId
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

class StoryEffectTest {
    // StoryEffectSchema's advanceClock: by is min(1) ("by" rows of oracle-story.ts).
    @Test
    fun `a clock only runs forward`() {
        // Given
        val expected =
            mapOf(-1 to "Clock dread can't advance by -1", 0 to "Clock dread can't advance by 0", 1 to null, 2 to null)

        // When
        val actual = expected.keys.associateWith { by -> refusal { StoryEffect.AdvanceClock(clockId("dread"), by) } }

        // Then
        assertEquals(expected, actual)
    }

    // A flag has no type of its own to print it, so the effect that sets one shows it: as the slug it was written as.
    @Test
    fun `an effect prints a flag as it was written`() {
        // Given
        val expected = "SetFlag(flag=lit, value=true)"

        // When
        val actual = StoryEffect.SetFlag(flagId("lit"), true).toString()

        // Then
        assertEquals(expected, actual)
    }
}
