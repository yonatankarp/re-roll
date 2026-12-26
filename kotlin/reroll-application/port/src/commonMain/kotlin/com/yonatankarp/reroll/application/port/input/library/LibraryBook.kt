package com.yonatankarp.reroll.application.port.input.library

/**
 * A book of the library, known by its [id]: its [title], the [licence] a book shipped with the game's rules is given
 * under (null for a book of the player's own), and its [sections] in the book's order.
 */
data class LibraryBook(val id: String, val title: String, val licence: String?, val sections: List<Section>) {
    /** A section of the book: the headings from the top of the book down to its own ([path]), kept in [file]. */
    data class Section(val path: List<String>, val file: String) {
        init {
            require(path.isNotEmpty()) { "A section has its heading" }
        }

        /** The section's own heading. */
        val heading: String get() = path.last()
    }
}
