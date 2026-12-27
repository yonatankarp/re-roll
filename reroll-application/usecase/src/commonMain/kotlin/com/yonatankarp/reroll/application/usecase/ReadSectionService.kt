package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.library.readAloudBoxes
import com.yonatankarp.reroll.application.port.output.LibrarySource

/** The sections of the books [source] keeps. */
class ReadSectionService(private val source: LibrarySource) : ReadSection {
    override suspend fun read(book: String, file: String, anchor: String?): SectionText =
        source.section(book, file, anchor)?.let(SectionText::Readable) ?: SectionText.Unreadable

    override suspend fun readAloud(book: String, file: String, anchor: String?): List<String> =
        source.section(book, file, anchor)?.let(::readAloudIn).orEmpty()
}

// Each read-aloud box of [markdown], its lines without the quote's `>`, the mark's line left out.
private fun readAloudIn(markdown: String): List<String> =
    readAloudBoxes(markdown).map { quote -> quote.drop(1).joinToString("\n") { it.removePrefix(">").removePrefix(" ") }.trim() }
