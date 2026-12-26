package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.library.ShelvedBook

/** Where the library's books are kept. */
interface LibrarySource {
    /** Every book kept, in the order it is kept in, each opened or told as one that cannot be. */
    fun books(): List<ShelvedBook>

    /**
     * The Markdown of [file] in the book [book], or, at an [anchor], of the heading inside it of that anchor and what
     * follows up to the next heading of its level or a higher one; or null where it cannot be read or holds no such
     * heading.
     */
    suspend fun section(book: String, file: String, anchor: String? = null): String?
}
