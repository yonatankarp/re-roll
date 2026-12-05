package com.yonatankarp.reroll.story

/** What happens, in order, wherever the story says something happens. Never nothing. */
class Effects(effects: List<StoryEffect>) {
    val all: List<StoryEffect> = effects.toList()

    init {
        require(all.isNotEmpty()) { "Something has to happen: no effects given" }
    }
}
