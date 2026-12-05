package com.yonatankarp.reroll.story

/** A side in the story, and the clocks that count its plans down. */
class Faction(val id: FactionId, clocks: List<Clock>) {
    val clocks: List<Clock> = clocks.toList()
}
