package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.SystemEffect

data class GainLuck(val amount: Int) : SystemEffect {
    override val references: List<ContentId> get() = emptyList()

    init {
        require(amount >= 1) { "Luck is gained one or more at a time, not $amount" }
    }
}
