package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.sound.ReadSound
import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath

/** Recordings held in memory, the bytes [recorded] at each path; every path asked for is kept, in order. */
class Recordings(private val recorded: Map<SoundPath, ByteArray> = emptyMap()) : ReadSound {
    val asked = mutableListOf<SoundPath>()

    override fun invoke(path: SoundPath): Sound {
        asked += path
        return recorded[path]?.let(Sound::Found) ?: Sound.Missing
    }
}
