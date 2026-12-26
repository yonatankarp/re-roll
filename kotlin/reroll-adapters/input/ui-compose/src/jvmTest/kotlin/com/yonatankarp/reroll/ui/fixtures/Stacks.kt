package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.library.ListBooks
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import kotlinx.coroutines.CompletableDeferred

/**
 * A library's stacks: the [books] it lists, after throwing for the first [failing] listings, and the [sections] it
 * reads, by `<book>/<file>`, any other unreadable; a section named in [torn] throws. It counts its listings and the
 * sections read, in turn. A section named in [held] is read only once its gate is opened.
 */
class Stacks(
    private val books: List<ShelvedBook> = listOf(ShelvedBook.Opened(theSrd()), ShelvedBook.Opened(aHomebrewBook())),
    private val sections: Map<String, String> = SRD_SECTIONS,
    private var failing: Int = 0,
    private val torn: Set<String> = emptySet(),
    private val held: Map<String, CompletableDeferred<Unit>> = emptyMap(),
) : ListBooks, ReadSection {
    var listings = 0
        private set
    val read = mutableListOf<String>()

    override fun list(): List<ShelvedBook> {
        listings++
        if (failing > 0) {
            failing--
            error("The shelf gave way")
        }
        return books
    }

    override suspend fun read(book: String, file: String, anchor: String?): SectionText {
        val at = "$book/$file"
        read += at
        held[at]?.await()
        if (at in torn) error("The page tore")
        return sections[at]?.let(SectionText::Readable) ?: SectionText.Unreadable
    }

    // No screen reads a section's read-aloud part yet.
    override suspend fun readAloud(book: String, file: String, anchor: String?): List<String> = emptyList()
}
