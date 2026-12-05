package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemEffect

/** A side in the story, and the clocks that count its plans down. */
class Faction<out E : SystemEffect>(val id: FactionId, clocks: List<Clock<E>>) {
    val clocks: List<Clock<E>> = clocks.toList()
}
