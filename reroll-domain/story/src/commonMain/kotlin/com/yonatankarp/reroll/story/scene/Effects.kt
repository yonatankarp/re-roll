package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * What happens, in order, wherever the story says something happens. Never nothing. Two are equal when the same
 * things happen in the same order.
 */
@ConsistentCopyVisibility
data class Effects<out E : SystemEffect> private constructor(val all: List<StoryEffect<E>>) {
    init {
        require(all.isNotEmpty()) { "Something has to happen: no effects given" }
    }

    companion object {
        /** These effects, kept as they are now whatever becomes of the list given. */
        operator fun <E : SystemEffect> invoke(effects: List<StoryEffect<E>>): Effects<E> = Effects(effects.toList())
    }
}
