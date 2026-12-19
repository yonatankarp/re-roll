package com.yonatankarp.reroll.dnd.feature

import kotlin.jvm.JvmInline

/** The named pool a feature counts its uses in, as Second Wind's "second-wind", which Tactical Mind spends too. */
@JvmInline
value class Pool private constructor(val name: String) {
    companion object {
        /** The pool [name] names; null for a blank name. */
        fun parse(name: String): Pool? = if (name.isNotBlank()) Pool(name) else null

        fun of(name: String): Pool = requireNotNull(parse(name)) { "A feature's uses are counted in a named pool" }
    }
}
