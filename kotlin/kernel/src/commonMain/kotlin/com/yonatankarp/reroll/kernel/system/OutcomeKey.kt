package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

/** How a story names one result of a check. */
@JvmInline
value class OutcomeKey(val value: String) {
    init {
        require(value.isNotBlank()) { "An outcome key can't be blank" }
    }

    override fun toString(): String = value
}
