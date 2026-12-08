package com.yonatankarp.reroll.application.port.input.sound

/** What came of reading a sound of the content. */
sealed interface Sound {
    /** The sound's bytes, as its file holds them, kept as they are now whatever becomes of the array. */
    class Found(bytes: ByteArray) : Sound {
        private val held = bytes.copyOf()

        /** A copy of the bytes, so whoever reads them cannot change the sound. */
        val bytes: ByteArray get() = held.copyOf()
    }

    /** There is no sound there, or it cannot be read. */
    data object Missing : Sound
}
