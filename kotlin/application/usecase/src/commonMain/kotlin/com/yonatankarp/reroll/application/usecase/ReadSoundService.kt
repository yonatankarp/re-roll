package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.sound.ReadSound
import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.SoundSource

/** [ReadSound] from [sounds]. */
class ReadSoundService(private val sounds: SoundSource) : ReadSound {
    override operator fun invoke(path: SoundPath): Sound = sounds.read(path)
}
