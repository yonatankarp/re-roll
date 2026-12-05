package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect

class VariantOption<out E : SystemEffect>(val weight: Int, val effects: Effects<E>) {
    init {
        require(weight >= 1) { "A variant option needs a weight of 1 or more, not $weight" }
    }
}
