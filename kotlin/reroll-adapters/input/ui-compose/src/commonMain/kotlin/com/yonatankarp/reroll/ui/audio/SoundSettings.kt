package com.yonatankarp.reroll.ui.audio

/**
 * What the player hears: everything at [volume], from 0 to 1, and each kind of sound on or off: the [ambience] of the
 * place a scene stands in, the [music] under it, the [effects] of its moments, and the [narration] of each scene read
 * aloud from its recording. The game starts with everything on but the narration, at seven tenths of full volume.
 */
data class SoundSettings(
    val volume: Float = 0.7f,
    val ambience: Boolean = true,
    val music: Boolean = true,
    val effects: Boolean = true,
    val narration: Boolean = false,
) {
    init {
        require(volume in 0f..1f) { "A volume runs from 0 to 1, not $volume" }
    }
}
