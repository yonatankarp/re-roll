package com.yonatankarp.reroll.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.told
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the book library's [screen]: [LibraryScreen.Listing] at first, then the books [cases] lists, the first open;
 * a book opened or closed, its headings searched, and a section read with the rulings other books make on it, each in
 * [scope], on [worker], off the thread that draws. Where listing the books throws, the screen has failed, until the
 * player tries again ([retry]); where reading a section or a ruling throws, it is told as unreadable.
 */
class LibraryHolder(
    private val cases: LibraryCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<LibraryScreen>(LibraryScreen.Listing)
    private var attempts = 0

    val screen: StateFlow<LibraryScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch { list() }
    }

    /** Lists the books afresh once listing them has failed; a second press while they are listed does nothing. */
    fun retry() {
        if (shown.value !is LibraryScreen.Failed) return
        attempts++
        shown.value = LibraryScreen.Listing
        viewModelScope.launch { list() }
    }

    /** Lists the headings of the book [id], or closes it where it is open, the search begun afresh. */
    fun openBook(id: String) {
        listed { state -> state.copy(open = if (state.open == id) null else id, query = "") }
    }

    /** Searches the open book's headings for [query]. */
    fun search(query: String) {
        listed { it.copy(query = query) }
    }

    /** Reads [section] of the open book, with the rulings other books make on it. */
    fun read(section: LibraryBook.Section) {
        val book = (shown.value as? LibraryScreen.Listed)?.book ?: return
        val reading = LibraryScreen.Reading(book.id, book.title, section)
        listed { it.copy(reading = reading) }
        viewModelScope.launch {
            val read = withContext(worker) {
                told({ reading.copy(text = SectionText.Unreadable) }) {
                    reading.copy(rulings = cases.rulings.on(book.id, section.file), text = cases.read.read(book.id, section.file))
                }
            }
            listed { if (it.reading == reading) it.copy(reading = read) else it }
        }
    }

    /** Puts the section being read away, back to the headings. */
    fun closeSection() {
        listed { it.copy(reading = null) }
    }

    /** What the ruling [ref] says, unreadable where reading it throws. */
    suspend fun ruling(ref: RulingRef): RulingText = withContext(worker) { told({ RulingText.Unreadable }) { cases.rulings.read(ref) } }

    private suspend fun list() {
        shown.value = withContext(worker) {
            told({ LibraryScreen.Failed(Notice(CANT_LIST, listOf(it)), attempts) }) {
                val books = cases.list.list()
                LibraryScreen.Listed(books.filterIsInstance<ShelvedBook.Opened>().map { it.book }, books.filterIsInstance<ShelvedBook.Unopened>())
            }
        }
    }

    private inline fun listed(crossinline change: (LibraryScreen.Listed) -> LibraryScreen.Listed) {
        shown.update { if (it is LibraryScreen.Listed) change(it) else it }
    }
}

/** The words for a library whose books cannot be listed. */
internal const val CANT_LIST = "The library couldn't be read. Try again; Details says what went wrong."
