package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.system.SystemEffect
import kotlin.jvm.JvmInline

/** Something about the adventure that differs from run to run. */
class Variant<out E : SystemEffect>(val id: Id, options: List<Option<E>>) {
    val options: List<Option<E>> = options.toList()

    init {
        require(this.options.size >= 2) { "A variant needs at least two options to differ by" }
    }

    /** The option a run gets: one roll of the [dice] below the sum of the weights, the heavier the likelier. */
    fun rolled(dice: Dice): Option<E> {
        var remaining = dice.below(options.sumOf { it.weight })
        return options.first { option ->
            remaining -= option.weight
            remaining < 0
        }
    }

    /** The slug of a variant, which can't be mistaken for the slug of anything else. */
    @JvmInline
    value class Id(private val slug: Slug) {
        override fun toString(): String = slug.toString()
    }

    class Option<out E : SystemEffect>(val weight: Int, val effects: Effects<E>) {
        init {
            require(weight >= 1) { "A variant option needs a weight of 1 or more, not $weight" }
        }
    }
}
