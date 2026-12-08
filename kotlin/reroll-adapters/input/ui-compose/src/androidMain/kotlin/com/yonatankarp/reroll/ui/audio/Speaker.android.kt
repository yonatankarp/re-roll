package com.yonatankarp.reroll.ui.audio

/**
 * Not written yet: Android has no speaker output until the mobile port gives it one (an `AudioTrack` fed by the
 * mixer), so the game is silent there. It opens nothing and says so, never pretending to play.
 */
actual fun openSpeaker(fill: (frames: Int) -> FloatArray): Speaker? = null
