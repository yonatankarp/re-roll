package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.system.SystemEffect

/** What happens, in order, wherever the story says something happens. Never nothing. */
class Effects<out E : SystemEffect>(effects: List<StoryEffect<E>>) {
    val all: List<StoryEffect<E>> = effects.toList()

    init {
        require(all.isNotEmpty()) { "Something has to happen: no effects given" }
    }
}
