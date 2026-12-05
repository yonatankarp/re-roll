package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertFailsWith

class OutcomeNameTest {
    // Rule: a story's results are found by this text, so text nobody could see or type is refused. It is the rule
    // an outcome group's name had in Outcomes.
    @Test
    fun cannotBeBlank() {
        for (text in listOf("", " ", "\t\n")) {
            assertFailsWith<IllegalArgumentException>("\"$text\" should be refused") { Outcomes.Name(text) }
        }
    }
}
