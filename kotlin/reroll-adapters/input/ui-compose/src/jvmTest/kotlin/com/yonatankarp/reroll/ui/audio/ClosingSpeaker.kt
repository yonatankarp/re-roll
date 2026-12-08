package com.yonatankarp.reroll.ui.audio

/** Speakers that play nothing and count the times they were let go. */
class ClosingSpeaker : Speaker {
    var closed = 0

    override fun close() {
        closed += 1
    }
}
