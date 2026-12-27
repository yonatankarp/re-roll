package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.library.ListBooks
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import kotlinx.coroutines.CompletableDeferred

/**
 * A library's stacks: the [books] it lists, after throwing for the first [failing] listings, and the [sections] it
 * reads, by `<book>/<file>`, any other unreadable; a section named in [torn] throws. It counts its listings and the
 * sections read, in turn. A section named in [held] is read only once its gate is opened. What a section marks to be
 * read aloud is [aloud]'s, by `<book>/<file>` or `<book>/<file>#<anchor>`, none for any other, each asked for counted
 * in [readAloud]; where the stacks are [aloudOnly], reading a section whole throws, as only the DM may.
 */
class Stacks(
    private val books: List<ShelvedBook> = listOf(ShelvedBook.Opened(theSrd()), ShelvedBook.Opened(aHomebrewBook())),
    private val sections: Map<String, String> = SRD_SECTIONS,
    private var failing: Int = 0,
    private val torn: Set<String> = emptySet(),
    private val held: Map<String, CompletableDeferred<Unit>> = emptyMap(),
    private val aloud: Map<String, List<String>> = emptyMap(),
    private val aloudOnly: Boolean = false,
) : ListBooks, ReadSection {
    var listings = 0
        private set
    val read = mutableListOf<String>()
    val readAloud = mutableListOf<String>()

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
        check(!aloudOnly) { "A player's screen read the DM's text of $at" }
        held[at]?.await()
        if (at in torn) error("The page tore")
        return sections[at]?.let(SectionText::Readable) ?: SectionText.Unreadable
    }

    override suspend fun readAloud(book: String, file: String, anchor: String?): List<String> {
        val at = "$book/$file" + anchor?.let { "#$it" }.orEmpty()
        readAloud += at
        return aloud[at].orEmpty()
    }
}
