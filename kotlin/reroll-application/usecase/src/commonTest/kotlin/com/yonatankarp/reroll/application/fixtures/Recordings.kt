package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.SoundSource

/** Sounds held in memory, the bytes [recorded] at each path; every path asked for is kept, in order. */
internal class Recordings(private val recorded: Map<SoundPath, ByteArray>) : SoundSource {
    val asked = mutableListOf<SoundPath>()

    override fun read(path: SoundPath): Sound {
        asked += path
        return recorded[path]?.let(Sound::Found) ?: Sound.Missing
    }
}
