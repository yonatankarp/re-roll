package com.yonatankarp.reroll.kernel.decision

import kotlin.jvm.JvmInline

data class Option(val id: Id, val label: String) {
    init {
        require(label.isNotBlank()) { "Option $id needs a label" }
    }

    /** How an answer names the option it picks. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "An option id can't be blank" }
        }

        override fun toString(): String = value
    }
}
