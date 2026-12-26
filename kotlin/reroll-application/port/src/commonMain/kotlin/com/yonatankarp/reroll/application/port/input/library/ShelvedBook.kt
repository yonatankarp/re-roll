package com.yonatankarp.reroll.application.port.input.library

/** A book on the library's shelf: one that opens, or one that cannot be opened. */
sealed interface ShelvedBook {
    /** The book's [id], the name it is kept under. */
    val id: String

    /** The [book], opened. */
    data class Opened(val book: LibraryBook) : ShelvedBook {
        override val id: String get() = book.id
    }

    /** The book kept as [id], which cannot be opened, for what [why] says. */
    data class Unopened(override val id: String, val why: String) : ShelvedBook
}
