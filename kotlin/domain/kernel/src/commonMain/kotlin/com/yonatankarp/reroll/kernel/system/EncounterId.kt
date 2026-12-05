package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

/** An adventure's own name for one of its encounters. */
@JvmInline
value class EncounterId(val value: String) {
    init {
        require(value.isNotBlank()) { "An encounter id can't be blank" }
    }

    override fun toString(): String = value
}
