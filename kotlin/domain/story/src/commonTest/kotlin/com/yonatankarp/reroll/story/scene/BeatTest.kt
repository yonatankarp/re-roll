package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.beatId
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals

class BeatTest {
    // BeatSchema: weight is positive ("beat weight" rows of oracle-story.ts).
    @Test
    fun `a beats weight is positive`() {
        // Given
        val expected = mapOf(
            -1 to "A beat needs a weight of 1 or more, not -1",
            0 to "A beat needs a weight of 1 or more, not 0",
            1 to null,
            2 to null,
        )

        // When
        val actual = expected.keys.associateWith { weight ->
            refusal { Beat<Nothing>(beatId("knock"), sceneId("hall"), null, weight) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
