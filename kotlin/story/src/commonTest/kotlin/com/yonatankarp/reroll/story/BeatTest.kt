package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class BeatTest {
    // BeatSchema: weight is positive ("beat weight" rows of oracle-story.ts).
    @Test
    fun aBeatsWeightIsPositive() {
        assertEquals(
            mapOf(
                -1 to "A beat needs a weight of 1 or more, not -1",
                0 to "A beat needs a weight of 1 or more, not 0",
                1 to null,
                2 to null,
            ),
            listOf(-1, 0, 1, 2).associateWith { weight ->
                refusal { Beat(beatId("knock"), sceneId("hall"), null, weight) }
            },
        )
    }
}
