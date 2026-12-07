package com.yonatankarp.reroll.application.port.input.content

/** What came of reading a picture of the content. */
sealed interface Picture {
    /** The picture's bytes, as its file holds them, kept as they are now whatever becomes of the array. */
    class Found(bytes: ByteArray) : Picture {
        private val held = bytes.copyOf()

        /** A copy of the bytes, so whoever reads them cannot change the picture. */
        val bytes: ByteArray get() = held.copyOf()
    }

    /** There is no picture there, or it cannot be read. */
    data object Missing : Picture
}
