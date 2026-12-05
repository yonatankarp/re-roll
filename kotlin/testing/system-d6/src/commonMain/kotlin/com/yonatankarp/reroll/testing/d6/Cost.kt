package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.system.OptionId

/** What winning through a round can cost, and the option that picks it. */
enum class Cost(val option: OptionId) {
    SpendLuck(OptionId("spendLuck")),
    TakeTime(OptionId("takeTime")),
}
