package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

/** How an answer names the option it picks. */
@JvmInline
value class OptionId(val value: String) {
    init {
        require(value.isNotBlank()) { "An option id can't be blank" }
    }

    override fun toString(): String = value
}
