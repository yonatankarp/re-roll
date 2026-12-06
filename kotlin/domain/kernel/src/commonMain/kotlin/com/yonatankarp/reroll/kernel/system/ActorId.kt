package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

// Deliberately loose: a system picks its own actor ids, and may reuse a foe's content id for one.
@JvmInline
value class ActorId(val value: String) {
    init {
        require(value.isNotBlank()) { "An actor id can't be blank" }
    }

    companion object {
        val PLAYER = ActorId("player")
    }
}
