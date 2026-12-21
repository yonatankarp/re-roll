package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath

/** Where the content's sounds are read from. */
interface SoundSource {
    /** The sound at [path], or [Sound.Missing] when there is none there or it cannot be read. */
    fun read(path: SoundPath): Sound
}
