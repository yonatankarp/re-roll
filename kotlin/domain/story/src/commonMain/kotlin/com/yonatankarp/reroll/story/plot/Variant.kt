package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect

/** Something about the adventure that differs from run to run. */
class Variant<out E : SystemEffect>(val id: VariantId, options: List<VariantOption<E>>) {
    val options: List<VariantOption<E>> = options.toList()

    init {
        require(this.options.size >= 2) { "A variant needs at least two options to differ by" }
    }
}
