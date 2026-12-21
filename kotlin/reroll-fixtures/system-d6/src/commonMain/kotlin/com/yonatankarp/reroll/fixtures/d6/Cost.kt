package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.decision.Option

/** What winning through a round can cost, and the option that picks it. */
enum class Cost(val option: Option.Id) {
    SpendLuck(Option.Id("spendLuck")),
    TakeTime(Option.Id("takeTime")),
}
