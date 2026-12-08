package com.yonatankarp.reroll.application.port.input.sound

/** A sound of the content, such as a scene's recorded reading, read from where [invoke]'s path says it is. */
interface ReadSound {
    operator fun invoke(path: SoundPath): Sound
}
