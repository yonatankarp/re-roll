package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertFailsWith

class OptionTest {
    // TypeScript DecisionSchema: an option's label is min(1) (oracle.ts "decision empty label false").
    @Test
    fun needsALabelThePlayerCanRead() {
        for (label in listOf("", "  ")) {
            assertFailsWith<IllegalArgumentException>("\"$label\"") { Option(Option.Id("a"), label) }
        }
    }
}
