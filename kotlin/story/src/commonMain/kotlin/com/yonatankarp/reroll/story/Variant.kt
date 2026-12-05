package com.yonatankarp.reroll.story

/** Something about the adventure that differs from run to run. */
class Variant(val id: VariantId, options: List<VariantOption>) {
    val options: List<VariantOption> = options.toList()

    init {
        require(this.options.size >= 2) { "A variant needs at least two options to differ by" }
    }
}
