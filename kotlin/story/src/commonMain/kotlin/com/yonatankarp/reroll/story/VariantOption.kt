package com.yonatankarp.reroll.story

class VariantOption(val weight: Int, val effects: Effects) {
    init {
        require(weight >= 1) { "A variant option needs a weight of 1 or more, not $weight" }
    }
}
