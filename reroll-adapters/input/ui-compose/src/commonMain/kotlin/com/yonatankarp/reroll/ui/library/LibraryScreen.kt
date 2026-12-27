package com.yonatankarp.reroll.ui.library

import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.ui.frame.Notice

/** What the book library shows. */
sealed interface LibraryScreen {
    /** The books are still being listed. */
    data object Listing : LibraryScreen

    /**
     * The books could not be listed, for what [notice] tells the player, who may try again; [attempt] counts the tries
     * again before it, so a try that fails again is a new failure, told again.
     */
    data class Failed(val notice: Notice, val attempt: Int = 0) : LibraryScreen

    /**
     * The [books] that open, in the order listed, and those that cannot be opened ([unopened]); the book whose
     * headings are listed ([open]), none when every book is closed; what the player searches its headings for
     * ([query]); and the section the player is [reading], none until one is chosen.
     */
    data class Listed(
        val books: List<LibraryBook>,
        val unopened: List<ShelvedBook.Unopened> = emptyList(),
        val open: String? = books.firstOrNull()?.id,
        val query: String = "",
        val reading: Reading? = null,
    ) : LibraryScreen {
        /** The book whose headings are listed. */
        val book: LibraryBook? get() = books.firstOrNull { it.id == open }

        /** The open book's sections whose heading holds what is searched for, letter case aside: all of them for nothing. */
        val found: List<LibraryBook.Section>
            get() = book?.sections.orEmpty().filter { it.heading.contains(query.trim(), ignoreCase = true) }
    }

    /**
     * The [section] of the book [book], titled [title], being read: the [rulings] other books make on it, and its
     * [text], none while it is being read.
     */
    data class Reading(
        val book: String,
        val title: String,
        val section: LibraryBook.Section,
        val rulings: List<RulingRef> = emptyList(),
        val text: SectionText? = null,
    )
}
