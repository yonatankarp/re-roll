package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.library.ShelvedBook

/** Where the library's books are kept. */
interface LibrarySource {
    /** Every book kept, in the order it is kept in, each opened or told as one that cannot be. */
    fun books(): List<ShelvedBook>

    /** The Markdown of [file] in the book [book], or null where it cannot be read. */
    suspend fun section(book: String, file: String): String?
}
