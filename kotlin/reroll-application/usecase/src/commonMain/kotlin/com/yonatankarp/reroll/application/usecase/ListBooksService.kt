package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.ListBooks
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.application.port.output.LibrarySource

/** The books [source] keeps: those that open, shipped first and then by title, then those that do not, as kept. */
class ListBooksService(private val source: LibrarySource) : ListBooks {
    override fun list(): List<ShelvedBook> {
        val books = source.books()
        val opened = books.filterIsInstance<ShelvedBook.Opened>()
            .sortedWith(compareBy({ it.book.licence == null }, { it.book.title.lowercase() }))
        return opened + books.filterIsInstance<ShelvedBook.Unopened>()
    }
}
