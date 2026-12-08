package com.yonatankarp.reroll.ui.audio

/**
 * Where a sound is mixed, each at its own [level] of the one volume: the ambience and the music under everything else,
 * each brought down to its [ducked] share of that while something should be heard over it.
 */
enum class Bus(val level: Float, val ducked: Float) {
    Ambience(0.35f, 0.3f),
    Music(0.3f, 0.35f),
    Effects(1f, 1f),
    Narration(1f, 1f),
}
