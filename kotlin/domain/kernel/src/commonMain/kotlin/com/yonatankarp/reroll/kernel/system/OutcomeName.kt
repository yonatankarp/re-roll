package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

/** What a story calls the way a check came out: one outcome's key, or a group of outcomes. */
@JvmInline
value class OutcomeName(val value: String) {
    init {
        require(value.isNotBlank()) { "An outcome name can't be blank" }
    }

    override fun toString(): String = value
}
