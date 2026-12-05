package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertFailsWith

class OutcomeKeyTest {
    // Rule: other values refer to this one by its text, so text nobody could see or type is refused.
    @Test
    fun cannotBeBlank() {
        for (text in listOf("", " ", "\t\n")) {
            assertFailsWith<IllegalArgumentException>("\"$text\" should be refused") { Outcomes.Key(text) }
        }
    }
}
