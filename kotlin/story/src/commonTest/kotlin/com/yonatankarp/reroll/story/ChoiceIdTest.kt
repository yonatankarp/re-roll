package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class ChoiceIdTest {
    // ChoiceIdSchema, from the "choiceId" rows of oracle-story.ts: digits at one end only are fine, digits alone are
    // a choice's place.
    @Test
    fun aChoiceIdIsASlugThatIsNotANumber() {
        val verdicts = mapOf(
            "a1" to true, "1a" to true, "1-" to true, "0x" to true, "go-north" to true, "a9" to true,
            "1" to false, "007" to false, "0" to false, "42" to false, "9" to false, "19" to false,
            "" to false, "-1" to false, "Go" to false, "1 " to false, "1.5" to false,
        )
        assertEquals(verdicts, verdicts.keys.associateWith { ChoiceId.parse(it) != null })
    }
}
