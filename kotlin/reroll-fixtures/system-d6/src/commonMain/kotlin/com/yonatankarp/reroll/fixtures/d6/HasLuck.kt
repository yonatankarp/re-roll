package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.system.SystemPredicate

data class HasLuck(val atLeast: Int) : SystemPredicate {
    init {
        require(atLeast >= 1) { "Having at least $atLeast luck is always true" }
    }
}
