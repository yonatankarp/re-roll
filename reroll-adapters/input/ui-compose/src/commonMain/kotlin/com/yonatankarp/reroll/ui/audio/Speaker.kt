package com.yonatankarp.reroll.ui.audio

/** The way out to a platform's speakers, which asks for the mixed sound as it needs it, until it is closed. */
fun interface Speaker {
    /** Stops asking and lets the speakers go. */
    fun close()
}

/**
 * This platform's speakers, opened at 48,000 stereo frames a second, asking [fill] for the next number of frames, on a
 * thread of their own, for as long as they are open; or none where the platform has no speaker output yet or no device
 * answers, so the game goes on silent.
 */
expect fun openSpeaker(fill: (frames: Int) -> FloatArray): Speaker?
