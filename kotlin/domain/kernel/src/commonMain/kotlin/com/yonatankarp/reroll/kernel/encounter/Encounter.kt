package com.yonatankarp.reroll.kernel.encounter

import kotlin.jvm.JvmInline

interface Encounter {
    val id: Id

    /** An adventure's own name for one of its encounters. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "An encounter id can't be blank" }
        }

        override fun toString(): String = value
    }
}
